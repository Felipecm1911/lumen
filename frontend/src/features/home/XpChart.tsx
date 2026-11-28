import { useState } from 'react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatDay } from '@/lib/format'

type Day = { day: string; xp: number }

/** XP por dia (30 dias): uma série só, então o título nomeia e não há legenda. Tabela alternativa para leitores de tela. */
export function XpChart({ data }: { data: Day[] }) {
  const [table, setTable] = useState(false)
  const total = data.reduce((s, d) => s + d.xp, 0)
  return (
    <section className="panel" aria-labelledby="xp-chart-title">
      <div className="mb-4 flex flex-wrap items-baseline justify-between gap-2">
        <h2 id="xp-chart-title" className="text-xl font-semibold">
          XP nos últimos 30 dias
        </h2>
        <div className="flex items-center gap-3 text-sm text-ink-soft">
          <span>{total} XP no período</span>
          <button className="font-bold text-lumen underline-offset-4 hover:underline" onClick={() => setTable((t) => !t)}>
            {table ? 'Ver gráfico' : 'Ver tabela'}
          </button>
        </div>
      </div>
      {table ? (
        <div className="max-h-64 overflow-auto">
          <table className="w-full text-left">
            <thead className="text-sm text-ink-soft">
              <tr>
                <th className="py-1 font-bold">Dia</th>
                <th className="py-1 text-end font-bold">XP</th>
              </tr>
            </thead>
            <tbody>
              {data.map((d) => (
                <tr key={d.day} className="border-t border-line">
                  <td className="py-1">{formatDay(d.day)}</td>
                  <td className="py-1 text-end tabular-nums">{d.xp}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="h-56" aria-hidden>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              accessibilityLayer={false}
              data={data}
              margin={{ top: 4, right: 0, left: -24, bottom: 0 }}
              barCategoryGap={2}
            >
              <CartesianGrid vertical={false} stroke="var(--line)" strokeOpacity={0.6} />
              <XAxis
                dataKey="day"
                tickFormatter={formatDay}
                tick={{ fill: 'var(--ink-soft)', fontSize: 12 }}
                tickLine={false}
                axisLine={{ stroke: 'var(--line)' }}
                interval="preserveStartEnd"
                minTickGap={24}
              />
              <YAxis tick={{ fill: 'var(--ink-soft)', fontSize: 12 }} tickLine={false} axisLine={false} allowDecimals={false} />
              <Tooltip
                cursor={{ fill: 'var(--sunken)' }}
                contentStyle={{
                  background: 'var(--surface)',
                  border: '1px solid var(--line)',
                  borderRadius: 12,
                  color: 'var(--ink)',
                }}
                labelFormatter={(d) => formatDay(String(d))}
                formatter={(v) => [`${v} XP`, 'Ganho']}
              />
              <Bar dataKey="xp" fill="var(--chart)" radius={[4, 4, 0, 0]} maxBarSize={18} isAnimationActive={false} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </section>
  )
}
