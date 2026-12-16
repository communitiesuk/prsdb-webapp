import test from 'node:test';
import assert from 'node:assert/strict';
import {assessSpikeRate, parseSpikeLog} from '../../../scripts/performance-tests/nft-spike-rate.mjs';

const request = (name, start, success = true) => ({name, start, end: start + 1, success});
const eligible = 'Registration: email form';
const marker = [
  {scenario: 'Baseline paid and council warmup', start: true, time: 0},
  {scenario: 'Baseline paid and council warmup', start: false, time: 10},
  {scenario: 'Spike phase anchor', start: true, time: 10},
  {scenario: 'Spike phase anchor', start: false, time: 11},
  {scenario: 'Synthetic workload', start: true, time: 11},
  {scenario: 'Synthetic workload', start: false, time: 1_300_000},
];
const data = requests => ({version: '3.16.0', simulation: 'uk.gov.communities.prsdb.webapp.performance.SpikeLoadSimulation', users: marker, requests, scenarios: [
  'Baseline paid and council warmup', 'Spike phase anchor', 'Synthetic workload',
]});
const assess = value => assessSpikeRate(value, {scenarioCount: 3, peakMinutes: 15});
const records = count => Array.from({length: count}, () => request(eligible, 360_010));

test('distinguishes 11999 from 12000 actual eligible starts', () => {
  assert.equal(assess(data(records(11_999))).minutes[0].status, 'below');
  assert.equal(assess(data(records(12_000))).minutes[0].status, 'met');
});

test('assesses each of the fifteen peak minutes independently', () => {
  const requests = [];
  for (let minute = 0; minute < 15; minute++) {
    const count = minute === 7 ? 11_999 : 12_000;
    for (let i = 0; i < count; i++) requests.push(request(eligible, 360_010 + 60_000 * minute));
  }
  const result = assess(data(requests));
  assert.equal(result.minutes.length, 15);
  assert.equal(result.minutes.filter(minute => minute.status === 'met').length, 14);
  assert.equal(result.minutes[7].status, 'below');
});

test('excludes mocks, witness probes and day-one login requests', () => {
  const excluded = [
    'Warm-up: Registration: email form',
    'Registration authentication: start',
    'Identity verification: simulator: submit',
    'Saved registration: remaining records',
    'Concurrent paid registration: Registration: persisted property',
  ];
  const result = assess(data([...records(11_999), ...excluded.map(name => request(name, 360_010))]));
  assert.equal(result.minutes[0].upper, 11_999);
  assert.equal(result.minutes[0].status, 'below');
});

test('counts known application forms and excludes their verification probes', () => {
  const requests = [
    'Saved registration: task list',
    'Organisation orgName: form',
    'Property update-bedrooms: submit 1',
    'Saved registration: saved bedrooms',
    'Organisation orgName: saved details',
    'Property update-bedrooms: saved details',
  ].map(name => request(name, 360_010));
  const minute = assess(data(requests)).minutes[0];
  assert.equal(minute.lower, 3);
  assert.equal(minute.upper, 3);
});

test('reports successful and failed eligible starts without excluding failures from the rate', () => {
  const minute = assess(data([
    request(eligible, 360_010),
    request(eligible, 360_011, false),
    request('Unrecognized request', 360_012, false),
  ])).minutes[0];
  assert.equal(minute.lower, 2);
  assert.equal(minute.eligibleOkLower, 1);
  assert.equal(minute.eligibleKoLower, 1);
  assert.equal(minute.unknown, 1);
});

test('unknown requests leave threshold-crossing rates indeterminate but do not invalidate proven bounds', () => {
  const unknownBelow = assess(data([...records(11_999), request('Unrecognized request', 360_010)]));
  assert.equal(unknownBelow.minutes[0].status, 'indeterminate');
  const knownTarget = assess(data([...records(12_000), request('Unrecognized request', 360_010)]));
  assert.equal(knownTarget.minutes[0].status, 'met');
  const value = data([...records(11_999), request(eligible, 360_010)]);
  value.users = marker.map(event => event.scenario === 'Spike phase anchor' ? {...event, time: event.start ? 15 : 16} : event);
  const result = assess(value);
  assert.equal(result.minutes[0].status, 'indeterminate');
  assert.equal(result.minutes[0].lower, 0);
  assert.equal(result.minutes[0].upper, 12_000);
});

test('genuine council and operator requests remain unknown without weakening the eligible-start gate', () => {
  const requests = [
    ...records(12_000),
    request('Council: dashboard', 360_010),
    request('Council search: LRN', 360_010),
    request('Council drilldown: LRN', 360_010),
    request('Operator: dashboard', 360_010),
  ];
  const minute = assess(data(requests)).minutes[0];
  assert.equal(minute.lower, 12_000);
  assert.equal(minute.upper, 12_004);
  assert.equal(minute.unknown, 4);
  assert.equal(minute.status, 'met');
});

test('missing user completion and malformed or truncated records fail closed', () => {
  const incomplete = data(records(12_000));
  incomplete.users = marker.slice(0, -1);
  assert.throws(() => assess(incomplete), /incomplete/i);
  assert.throws(() => parseSpikeLog(Buffer.from([0, 0, 0])), /truncated/i);
  assert.throws(() => parseSpikeLog(Buffer.from([255])), /record/i);
});

test('parses Gatling 3.16 user and request records including cached names', () => {
  const int = n => { const b = Buffer.alloc(4); b.writeInt32BE(n); return b; };
  const str = text => text ? Buffer.concat([int(text.length), Buffer.from(text, 'latin1'), Buffer.from([0])]) : int(0);
  const header = Buffer.concat([
    Buffer.from([0]), str('3.16.0'), str('uk.gov.communities.prsdb.webapp.performance.SpikeLoadSimulation'),
    Buffer.alloc(8), str(''), int(3),
    ...data([]).scenarios.map(str), int(0),
  ]);
  const user = (scenario, start, time) => Buffer.concat([Buffer.from([2]), int(scenario), Buffer.from([start ? 1 : 0]), int(time)]);
  const response = (cached, time) => Buffer.concat([
    Buffer.from([1]), int(0), int(cached ? -1 : 1), ...(cached ? [] : [str(eligible)]),
    int(time), int(time + 1), Buffer.from([1]), int(cached ? -2 : 2), ...(cached ? [] : [str('')]),
  ]);
  const log = Buffer.concat([
    header,
    ...marker.slice(0, -1).map(event => user(data([]).scenarios.indexOf(event.scenario), event.start, event.time)),
    response(false, 360_010), response(true, 360_011), user(2, false, 1_300_000),
  ]);
  const parsed = parseSpikeLog(log);
  assert.equal(assess(parsed).minutes[0].lower, 2);
  assert.throws(() => parseSpikeLog(log.subarray(0, log.length - 1)), /truncated/i);
  assert.throws(() => assess(parseSpikeLog(Buffer.concat([header, user(0, true, 0)]))), /incomplete/i);
  assert.throws(() => parseSpikeLog(Buffer.concat([log, response(true, 360_012)])), /record after completion/i);
});

test('aggregate output contains no request or scenario identities', () => {
  const result = assess(data([...records(12_000), request('private-identity-and-parameters', 360_010)]));
  assert.doesNotMatch(JSON.stringify(result), /private-identity|Synthetic workload|email form/);
});
