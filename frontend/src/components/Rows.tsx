export function Rows({rows}: { rows: { label: string; value: string }[] }) {
    return (
        <dl className="rows">
            {rows.map(({label, value}) => (
                <div key={label}>
                    <dt>{label}</dt>
                    <dd>{value}</dd>
                </div>
            ))}
        </dl>
    )
}
