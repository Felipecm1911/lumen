package br.com.lumen.files;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import br.com.lumen.shared.RateLimiter;
import br.com.lumen.shared.error.BusinessException;
import br.com.lumen.shared.security.CurrentUser;

/**
 * Imagens das aulas. Só professores e admins enviam; qualquer usuário logado vê. O tipo é decidido pelos
 * primeiros bytes do arquivo (não pelo nome nem pelo que o navegador declarou): um HTML renomeado para .png
 * é recusado, e a resposta sai com nosniff.
 */
@RestController
class FileController {

    static final int MAX_BYTES = 2 * 1024 * 1024;

    record Uploaded(UUID id, String url) {}

    private final JdbcTemplate jdbc;
    private final RateLimiter rateLimiter;

    FileController(JdbcTemplate jdbc, RateLimiter rateLimiter) {
        this.jdbc = jdbc;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping(value = "/api/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    Uploaded upload(@RequestParam("file") MultipartFile file) throws IOException {
        CurrentUser u = CurrentUser.get();
        if (!u.isStaff()) {
            throw BusinessException.forbidden("Só professores e administradores enviam imagens.");
        }
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw BusinessException.badRequest("Envie uma imagem de até 2 MB.");
        }
        rateLimiter.hit("upload:" + u.id(), 60, Duration.ofHours(1), "Limite de 60 imagens por hora atingido.");
        byte[] data = file.getBytes();
        String type = ImageType.detect(data);
        if (type == null) {
            throw BusinessException.badRequest("Formato não aceito. Use PNG, JPEG, WebP ou GIF.");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("insert into file_blob (id, owner_id, content_type, size_bytes, data) values (?, ?, ?, ?, ?)", id, u.id(),
                type, data.length, data);
        return new Uploaded(id, "/api/files/" + id);
    }

    @GetMapping("/api/files/{id}")
    @Transactional(readOnly = true)
    ResponseEntity<byte[]> download(@PathVariable UUID id) {
        Map<String, Object> row = jdbc.query("select content_type, data from file_blob where id = ?",
                rs -> rs.next() ? Map.of("type", rs.getString(1), "data", rs.getBytes(2)) : null, id);
        if (row == null) {
            throw BusinessException.notFound("Imagem não encontrada.");
        }
        // id aleatório e conteúdo imutável: o navegador pode guardar para sempre
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType((String) row.get("type")))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body((byte[]) row.get("data"));
    }
}
