export function assertUniqueFixtures(rows, fields) {
  for (const field of fields) {
    const values = rows.map(row => row?.[field]);
    if (values.some(value => value === undefined || value === null || value === '') ||
      new Set(values).size !== values.length) {
      throw new Error(`Spike fixtures have missing or duplicate ${field}`);
    }
  }
}

export function selectMatchedFixtures(prepared, current, fields, count, uniqueFields, extra = () => true) {
  if (!Array.isArray(prepared) || !Array.isArray(current) || !Number.isSafeInteger(count) || count < 1) {
    throw new Error('Invalid spike fixture inventory');
  }
  const key = row => JSON.stringify(fields.map(field => row?.[field]));
  const byKey = new Map(current.map(row => [key(row), row]));
  if (byKey.size !== current.length) throw new Error('Duplicate spike fixture identity');
  const selected = prepared.slice(0, count).map(row => byKey.get(key(row)));
  if (selected.length !== count || selected.some(row => !row || !extra(row))) {
    throw new Error('Spike invitation tokens do not match this run');
  }
  assertUniqueFixtures(selected, uniqueFields);
  return selected;
}
