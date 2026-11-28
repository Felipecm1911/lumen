package br.com.lumen.shared.security;

import java.io.Serializable;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Usuário logado, guardado na sessão. getName() devolve o id: o Spring Session indexa as sessões por ele,
 * o que permite derrubar as sessões de quem mudou de perfil ou foi desativado.
 */
public record CurrentUser(UUID id, String email, String name, Role role) implements Principal, Serializable {

    @Override
    public String getName() {
        return id.toString();
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isStaff() {
        return role == Role.ADMIN || role == Role.TEACHER;
    }

    public Authentication toAuthentication() {
        return UsernamePasswordAuthenticationToken.authenticated(this, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }

    /** Usuário da requisição atual; as rotas de negócio exigem login. */
    public static CurrentUser get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CurrentUser u) {
            return u;
        }
        throw new IllegalStateException("Sem usuário autenticado");
    }
}
