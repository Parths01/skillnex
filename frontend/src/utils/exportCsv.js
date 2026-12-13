export function serializeCsvValue(value) {
  const text = String(value ?? '')
  const safeText = typeof value === 'string' && /^\s*[=+\-@]/.test(text)
    ? `'${text}`
    : text
  return `"${safeText.replaceAll('"', '""')}"`
}

export function exportCsv(rows, fileName, emptyMessage) {
  const exportRows = rows.length ? rows : [{ Message: emptyMessage }]
  const headers = Object.keys(exportRows[0])
  const csv = [headers, ...exportRows.map(row => headers.map(header => row[header]))]
    .map(values => values.map(serializeCsvValue).join(','))
    .join('\r\n')
  const blob = new Blob([`\uFEFF${csv}`], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
