export function Field({label, choices, ...props}) {
  return <label>{label}
    {choices ? <select {...props}>
      {Object.entries(choices).map(([value,text])=><option key={value} value={value}>{text}</option>)}
    </select> : <input {...props}/>}
  </label>
}

export function DataTable({rows, columns}) {
  if (!rows.length) return <p>No records yet.</p>
  return <div className="scroll"><table>
    <thead><tr>{Object.entries(columns).map(([key,label])=><th key={key} scope="col">{label}</th>)}</tr></thead>
    <tbody>{rows.map(row=><tr key={row.id}>{Object.keys(columns).map(key=>
      <td key={key}>{String(row[key] ?? '—')}</td>)}</tr>)}</tbody>
  </table></div>
}
