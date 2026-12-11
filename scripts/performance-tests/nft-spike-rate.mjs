const eligibleRegistration = new Set([
  'start page', 'privacy preflight form', 'accept privacy notice',
  'confirm identity form', 'confirm identity', 'email form', 'submit email',
  'phone form', 'submit phone', 'landlord type form', 'submit landlord type',
  'address in UK form', 'submit address in UK', 'address lookup form',
  'submit address lookup', 'address selection form', 'select manual address',
  'manual address form', 'submit manual address', 'check answers form',
  'confirm registration', 'confirmation',
]);
const savedForms = new Set([
  'list', 'task list', 'selected address form', 'select address', 'property type form',
  'property type', 'bedrooms form', 'save bedrooms', 'next step', 'delete form', 'delete', 'confirmation',
]);
const propertyLabel = '(?:update-bedrooms|update-furnished-status|update-households-and-tenants|' +
  'update-rent-frequency-and-amount|update-rent-includes-bills|update-correspondence-email|' +
  'licensing SELECTIVE_LICENCE|selected correspondence address|manual correspondence address|' +
  'account correspondence email|custom bills|bills excluded|vacant|occupied|tenancy provide-later completion)';
const propertyForm = new RegExp(`^Property ${propertyLabel}: (?:form [0-9]+|submit [0-9]+|check answers|confirm)$`);
const propertyWitness = new RegExp(`^Property ${propertyLabel}: saved details$`);
const organisationLabel = '(?:orgName|emailAddress|phoneNumber|main contact|address \\(selected\\)|address \\(manual\\))';
const organisationForm = new RegExp(`^Organisation ${organisationLabel}: (?:form|submit|in UK form|in UK|lookup form|lookup|` +
  'selection form|select|manual form|submit manual)$');
const organisationWitness = new RegExp(`^Organisation ${organisationLabel}: saved details$`);

function classify(name) {
  if (name.startsWith('Warm-up: ') ||
      /(?:^|: )(?:One Login|Internal-access) simulator: /.test(name) ||
      /(?:^|: )Identity verification: /.test(name) ||
      /authentication: (start|callback|protected dashboard)$/.test(name) ||
      name === 'Saved registration: remaining records' || name === 'Saved registration: saved bedrooms' ||
      propertyWitness.test(name) || organisationWitness.test(name) ||
      name === 'Concurrent paid registration: Registration: persisted property') return 'excluded';
  if ((name.startsWith('Saved registration: ') && savedForms.has(name.substring('Saved registration: '.length))) ||
      propertyForm.test(name) || organisationForm.test(name)) return 'eligible';
  const registration = name.replace(/^Linked paid landlord: /, '');
  if (registration.startsWith('Registration: ') &&
      eligibleRegistration.has(registration.substring('Registration: '.length))) return 'eligible';
  return 'unknown';
}

export function parseSpikeLog(buffer) {
  let position = 0;
  const cache = new Map();
  const users = [];
  const requests = [];
  const started = new Set();
  const ended = new Set();
  let header;
  function bytes(length) {
    if (!Number.isSafeInteger(length) || length < 0 || position + length > buffer.length) {
      throw new Error('Truncated or invalid Gatling record');
    }
    const result = buffer.subarray(position, position + length);
    position += length;
    return result;
  }
  const byte = () => bytes(1).readUInt8();
  const int = () => bytes(4).readInt32BE();
  function string() {
    const size = int();
    if (size === 0) return '';
    if (size < 0 || size > 1_048_576) throw new Error('Invalid Gatling string length');
    const value = bytes(size);
    const encoding = byte();
    if (encoding === 0) return value.toString('latin1');
    if (encoding === 1 && size % 2 === 0) return value.toString('utf16le');
    throw new Error('Invalid Gatling string encoding');
  }
  function cached() {
    const index = int();
    if (index < 0) {
      if (!cache.has(-index)) throw new Error('Invalid Gatling string reference');
      return cache.get(-index);
    }
    if (index !== cache.size + 1) throw new Error('Invalid Gatling string index');
    const value = string();
    cache.set(index, value);
    return value;
  }
  function count(max) {
    const result = int();
    if (result < 0 || result > max) throw new Error('Invalid Gatling record count');
    return result;
  }
  function groups() {
    for (let i = count(100); i > 0; i--) cached();
  }
  function boolean() {
    const value = byte();
    if (value !== 0 && value !== 1) throw new Error('Invalid Gatling boolean');
    return value === 1;
  }
  while (position < buffer.length) {
    const kind = byte();
    if (kind === 0 && !header) {
      const version = string();
      const simulation = string();
      bytes(8);
      string();
      const scenarios = Array.from({length: count(100_000)}, string);
      for (let i = count(10_000); i > 0; i--) bytes(count(1_048_576));
      header = {version, simulation, scenarios};
    } else if (!header) {
      throw new Error('Missing Gatling run record');
    } else if (kind === 1) {
      if (ended.size === header.scenarios.length) throw new Error('Request record after completion');
      groups();
      const name = cached();
      const start = int();
      const end = int();
      const success = boolean();
      cached();
      if (start < 0 || end < start) throw new Error('Invalid Gatling request timestamps');
      requests.push({name, start, end, success});
    } else if (kind === 2) {
      const index = int();
      const start = boolean();
      const time = int();
      if (index < 0 || index >= header.scenarios.length || time < 0) throw new Error('Invalid Gatling user event');
      if (start ? started.has(index) || ended.has(index) : !started.has(index) || ended.has(index)) {
        throw new Error('Invalid Gatling user event order');
      }
      (start ? started : ended).add(index);
      users.push({scenario: header.scenarios[index], start, time});
    } else if (kind === 3) {
      groups();
      const start = int();
      const end = int();
      const duration = int();
      boolean();
      if (start < 0 || end < start || duration < 0) throw new Error('Invalid Gatling group');
    } else if (kind === 4) {
      cached();
      int();
    } else {
      throw new Error('Unsupported Gatling record');
    }
  }
  if (!header) throw new Error('Missing Gatling run record');
  return {...header, requests, users};
}

export function assessSpikeRate(data, {scenarioCount, peakMinutes}) {
  if (data.version !== '3.16.0' ||
      data.simulation !== 'uk.gov.communities.prsdb.webapp.performance.SpikeLoadSimulation' ||
      data.scenarios.length !== scenarioCount ||
      new Set(data.scenarios).size !== scenarioCount) throw new Error('Incomplete or unsupported Gatling run');
  const events = new Map(data.scenarios.map(name => [name, {start: [], end: []}]));
  for (const event of data.users) {
    const state = events.get(event.scenario);
    if (!state || !Number.isInteger(event.time)) throw new Error('Invalid Gatling user event');
    state[event.start ? 'start' : 'end'].push(event.time);
  }
  for (const state of events.values()) {
    if (state.start.length !== 1 || state.end.length !== 1 || state.end[0] < state.start[0]) {
      throw new Error('Incomplete Gatling user events');
    }
  }
  const warmup = events.get('Baseline paid and council warmup');
  const marker = events.get('Spike phase anchor');
  if (!warmup || !marker || marker.start[0] < warmup.end[0]) throw new Error('Incomplete spike phase boundary');
  // Gatling 3.16 logs warmup end before building child injections, and logs
  // the marker start only after that shared injection timestamp is created.
  const earliest = warmup.end[0];
  const latest = marker.start[0];
  const finalPeakEnd = latest + 360_000 + peakMinutes * 60_000;
  if (Math.max(...data.users.map(event => event.time)) < finalPeakEnd) throw new Error('Incomplete spike peak');
  const minutes = Array.from({length: peakMinutes}, (_, minute) => {
    const offset = 360_000 + minute * 60_000;
    const first = earliest + offset;
    const last = latest + offset;
    let lower = 0;
    let upper = 0;
    let unknown = 0;
    let eligibleOkLower = 0;
    let eligibleKoLower = 0;
    for (const request of data.requests) {
      if (request.start < first || request.start >= last + 60_000) continue;
      const category = classify(request.name);
      if (category === 'unknown') unknown++;
      if (category !== 'excluded') upper++;
      if (category === 'eligible' && request.start >= last && request.start < first + 60_000) {
        if (typeof request.success !== 'boolean') throw new Error('Invalid Gatling request outcome');
        lower++;
        if (request.success) eligibleOkLower++;
        else eligibleKoLower++;
      }
    }
    let status = 'indeterminate';
    if (!unknown && lower >= 12_000) status = 'met';
    else if (!unknown && upper < 12_000) status = 'below';
    return {minute: minute + 1, lower, upper, eligibleOkLower, eligibleKoLower, unknown, status};
  });
  return {boundaryUncertaintyMs: latest - earliest, minutes};
}
