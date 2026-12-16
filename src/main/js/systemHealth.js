const MINUTE_MS = 60_000;
const IMAGE_EXPIRY_MS = 15 * MINUTE_MS;

export function initSystemHealth(fetchGrid = fetch) {
    const dashboard = document.getElementById('system-health');
    if (!dashboard) {
        return;
    }

    const timeRange = dashboard.querySelector('#hours');
    const refreshInterval = dashboard.querySelector('#refresh');
    const refreshError = dashboard.querySelector('#health-error');
    const staleWarning = dashboard.querySelector('#health-stale');
    let grid = dashboard.querySelector('#health-grid');
    let displayedHours = timeRange.value;
    let refreshTimer;
    let activeRequest;

    dashboard.querySelector('.prsd-health__controls').hidden = false;
    initFullscreen(dashboard);
    timeRange.addEventListener('change', refreshGrid);
    refreshInterval.addEventListener('change', onRefreshIntervalChange);
    // Image errors don't bubble. Capture them on the dashboard so this survives grid replacement.
    dashboard.addEventListener('error', onImageError, { capture: true });
    // Initial images may have failed before this module ran.
    for (const image of grid.querySelectorAll('img[data-fetched]')) {
        if (image.complete && image.naturalWidth === 0) {
            showChartUnavailable(image);
        }
    }
    setInterval(checkChartAge, MINUTE_MS);
    scheduleNextRefresh();

    function autoRefreshIsActive() {
        return refreshInterval.value !== '0';
    }

    function onRefreshIntervalChange() {
        const chartsAreStale = !staleWarning.hidden;
        if (chartsAreStale && autoRefreshIsActive()) {
            refreshGrid();
            return;
        }

        scheduleNextRefresh();
    }

    function scheduleNextRefresh() {
        clearTimeout(refreshTimer);
        if (autoRefreshIsActive() && !activeRequest && !refreshInterval.disabled) {
            const minutes = Number(refreshInterval.value);
            refreshTimer = setTimeout(refreshGrid, minutes * MINUTE_MS);
        }
    }

    async function refreshGrid() {
        clearTimeout(refreshTimer);
        activeRequest?.abort();
        activeRequest = new AbortController();
        const { signal } = activeRequest;
        const requestedHours = timeRange.value;
        const url = `${dashboard.dataset.gridUrl}?hours=${requestedHours}`;

        try {
            const response = await fetchGrid(url, { signal, redirect: 'manual' });
            if (signal.aborted) {
                return;
            }
            // A redirect may be the sign-in page. Don't follow it or leave charts visible.
            if (response.type === 'opaqueredirect' || [401, 403].includes(response.status)) {
                stopAfterAccessLoss();
                return;
            }

            const newGrid = await readGrid(response);
            if (!signal.aborted) {
                grid.replaceWith(newGrid);
                grid = newGrid;
                displayedHours = requestedHours;
                staleWarning.hidden = true;
                refreshError.hidden = grid.dataset.empty !== 'true';
            }
        } catch {
            // A temporary failure leaves the last successful grid in place.
            if (!signal.aborted) {
                timeRange.value = displayedHours;
                refreshError.hidden = false;
            }
        } finally {
            // A time-range change can supersede this request. Only the newest one owns the timer.
            if (!signal.aborted) {
                activeRequest = null;
                scheduleNextRefresh();
            }
        }
    }

    function stopAfterAccessLoss() {
        grid.replaceChildren();
        staleWarning.hidden = true;
        refreshError.textContent = refreshError.dataset.accessError;
        refreshError.hidden = false;
        refreshInterval.disabled = true;
        timeRange.disabled = true;
    }

    function checkChartAge() {
        const expiredCharts = [...grid.querySelectorAll(':not([hidden]) > img[data-fetched]')]
            .filter(image => Date.now() - Number(image.dataset.fetched) >= IMAGE_EXPIRY_MS);

        // Keep an intentionally paused snapshot, but don't present expired charts as live data.
        staleWarning.hidden = autoRefreshIsActive() || expiredCharts.length === 0;
        if (autoRefreshIsActive()) {
            expiredCharts.forEach(showChartUnavailable);
        }
    }
}

async function readGrid(response) {
    if (!response.ok) {
        throw new Error(`Dashboard refresh failed: ${response.status}`);
    }
    const fragment = new DOMParser().parseFromString(await response.text(), 'text/html');
    const grid = fragment.querySelector('#health-grid');
    if (!grid) {
        throw new Error('Dashboard grid missing');
    }
    return grid;
}

function onImageError(event) {
    if (event.target.matches('img[data-fetched]')) {
        showChartUnavailable(event.target);
    }
}

function showChartUnavailable(image) {
    const chart = image.parentElement;
    const unavailableMessage = chart.nextElementSibling;
    chart.hidden = true;
    unavailableMessage.hidden = false;
}

function initFullscreen(dashboard) {
    const fullscreenButton = dashboard.querySelector('#fullscreen');
    const enterLabel = fullscreenButton.textContent;
    const exitLabel = fullscreenButton.dataset.exitLabel;
    fullscreenButton.hidden = !document.fullscreenEnabled;
    fullscreenButton.addEventListener('click', () => {
        if (document.fullscreenElement) {
            document.exitFullscreen();
        } else {
            dashboard.requestFullscreen();
        }
    });
    document.addEventListener('fullscreenchange', () => {
        fullscreenButton.textContent = document.fullscreenElement === dashboard ? exitLabel : enterLabel;
    });
}
