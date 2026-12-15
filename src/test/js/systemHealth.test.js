import assert from 'node:assert/strict';
import { afterEach, beforeEach, mock, test } from 'node:test';
import jsdom from 'global-jsdom';
import { initSystemHealth } from '#main-javascript/systemHealth.js';

let cleanup;
let fetchGrid;

const accessError = 'Dashboard refresh has stopped. Reload the page to check your access and sign in again if needed.';
const refreshError = 'Unable to refresh the dashboard.';

const dashboard = {
    get gridText() {
        return document.querySelector('#health-grid').textContent;
    },
    get selectedHours() {
        return Number(document.querySelector('#hours').value);
    },
    get errorMessage() {
        return document.querySelector('#health-error:not([hidden])')?.textContent;
    },
    get staleWarningVisible() {
        return !document.querySelector('#health-stale').hidden;
    },
    get chartVisible() {
        return document.querySelector('#health-grid img:not([hidden])') !== null;
    },
    get controlsDisabled() {
        return document.querySelector('#refresh').disabled && document.querySelector('#hours').disabled;
    },
    turnOffAutoRefresh() {
        const refresh = document.querySelector('#refresh');
        refresh.value = '0';
        refresh.dispatchEvent(new window.Event('change'));
    },
    async changeTimeRange(hours) {
        const timeRange = document.querySelector('#hours');
        timeRange.value = String(hours);
        timeRange.dispatchEvent(new window.Event('change'));
        await new Promise(resolve => setImmediate(resolve));
    },
};

beforeEach(t => {
    cleanup = jsdom(`<section id="system-health" data-grid-url="/grid">
        <div class="prsd-health__controls">
            <select id="hours"><option>3</option><option>6</option></select>
            <select id="refresh"><option>1</option><option>0</option></select>
            <button id="fullscreen"></button>
        </div>
        <p id="health-error" data-access-error="${accessError}" hidden>${refreshError}</p>
        <p id="health-stale" hidden></p>
        <div id="health-grid">Old<img data-fetched="0"><p hidden></p></div></section>`);
    t.mock.timers.enable({ apis: ['setTimeout', 'setInterval', 'Date'], now: 0 });
    fetchGrid = mock.fn(async () => new Response('<div id="health-grid">New</div>'));
    initSystemHealth(fetchGrid);
});

afterEach(() => cleanup());

async function advanceMinutes(t, minutes = 1) {
    t.mock.timers.tick(minutes * 60_000);
    await new Promise(resolve => setImmediate(resolve));
}

test('auto-refresh replaces the grid after one minute', async t => {
    await advanceMinutes(t);
    assert.equal(dashboard.gridText, 'New');
});

test('turning off auto-refresh cancels the scheduled request', async t => {
    dashboard.turnOffAutoRefresh();
    await advanceMinutes(t);
    assert.equal(fetchGrid.mock.callCount(), 0);
});

test('a temporary failure retains the grid until a successful retry', async t => {
    fetchGrid.mock.mockImplementationOnce(async () => new Response('', { status: 503 }));
    await advanceMinutes(t);
    assert.equal(dashboard.errorMessage, refreshError);
    assert.equal(dashboard.gridText, 'Old');

    await advanceMinutes(t);
    assert.equal(dashboard.errorMessage, undefined);
    assert.equal(dashboard.gridText, 'New');
});

test('a failed range change restores the range of the last successful grid', async () => {
    dashboard.turnOffAutoRefresh();
    await dashboard.changeTimeRange(6);
    fetchGrid.mock.mockImplementationOnce(async () => new Response('', { status: 503 }));

    await dashboard.changeTimeRange(3);

    assert.equal(dashboard.errorMessage, refreshError);
    assert.equal(dashboard.gridText, 'New');
    assert.equal(dashboard.selectedHours, 6);
});

test('with auto-refresh off, old charts stay visible with a warning until replaced', async t => {
    dashboard.turnOffAutoRefresh();
    await advanceMinutes(t, 14);
    assert.equal(dashboard.staleWarningVisible, false);

    await advanceMinutes(t);
    assert.equal(dashboard.staleWarningVisible, true);
    assert.equal(dashboard.chartVisible, true);

    await dashboard.changeTimeRange(6);
    assert.equal(dashboard.staleWarningVisible, false);
});

test('a redirect clears the grid, explains how to regain access and stops polling', async t => {
    fetchGrid.mock.mockImplementation(async () => ({ type: 'opaqueredirect' }));
    await advanceMinutes(t);
    assert.equal(dashboard.gridText, '');
    assert.equal(dashboard.controlsDisabled, true);
    assert.equal(dashboard.errorMessage, accessError);

    await advanceMinutes(t);
    assert.equal(fetchGrid.mock.callCount(), 1);
});
