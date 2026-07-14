let allKits = [];
let allLogs = [];

document.addEventListener('DOMContentLoaded', () => {
    // Determine user role and load initial data
    const user = JSON.parse(localStorage.getItem('currentUser'));
    if (user) {
        applyRoleVisibility(user.role);
    }
    
    // Initial fetch
    refreshData();
    
    // Set periodic sync
    setInterval(refreshData, 30000); // refresh every 30 seconds
    
    // Bind change listener for auto safety recommendation
    const checkPathogen = document.getElementById('check-pathogen-detected');
    const selectStatus = document.getElementById('log-safety-status');
    if (checkPathogen) checkPathogen.addEventListener('change', updateSafetyAssessment);
    if (selectStatus) selectStatus.addEventListener('change', updateSafetyAssessment);
    
    // Trigger initial assessment
    updateSafetyAssessment();
});

// Setup tab switches
function showSection(sectionId) {
    // Hide all sections
    document.querySelectorAll('.dashboard-section').forEach(s => s.classList.remove('active'));
    // Deactivate all menu items
    document.querySelectorAll('.menu-item').forEach(m => m.classList.remove('active'));
    
    // Show target section
    const activeSection = document.getElementById(`section-${sectionId}`);
    const activeMenu = document.getElementById(`menu-${sectionId}`);
    
    if (activeSection) activeSection.classList.add('active');
    if (activeMenu) activeMenu.classList.add('active');
    
    // Update titles
    const titles = {
        'overview': { title: 'Overview Dashboard', subtitle: 'Real-time biological contamination tracker' },
        'kits': { title: 'Testing Kits Management', subtitle: 'Personalized bacteriological assays list' },
        'logs': { title: 'Contamination Log Sheets', subtitle: 'Detailed verification records at delivery points' },
        'analytics': { title: 'Safety Analytics', subtitle: 'Detailed contamination mapping and trends' }
    };
    
    if (titles[sectionId]) {
        document.getElementById('page-title-text').textContent = titles[sectionId].title;
        document.getElementById('page-subtitle-text').textContent = titles[sectionId].subtitle;
    }
}

// Adjust UI for Roles
function applyRoleVisibility(role) {
    if (role === 'ADMIN') {
        document.querySelectorAll('.admin-only').forEach(el => el.style.display = 'block');
        document.querySelectorAll('.tester-only').forEach(el => el.style.display = 'none');
        // Let admins log tests too, but hide field tester operational guidelines
        const testerBlock = document.getElementById('tester-kit-info-block');
        if (testerBlock) testerBlock.style.display = 'none';
    } else {
        document.querySelectorAll('.admin-only').forEach(el => el.style.display = 'none');
        document.querySelectorAll('.tester-only').forEach(el => el.style.display = 'block');
    }
}

// Fetch lists
async function refreshData() {
    try {
        allKits = await API.listKits();
        allLogs = await API.listLogs();
        
        updateMetrics();
        renderOverviewTable();
        renderKitsTable();
        renderLogsTable();
        renderAnalytics();
        populateSelectors();
        renderRecentActivity();
    } catch (e) {
        console.error('Data sync failed', e);
    }
}

// Format Dates
function formatDate(dateString) {
    const d = new Date(dateString);
    if (isNaN(d.getTime())) return dateString;
    return d.toLocaleString('en-US', {
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
    });
}

// Populate Dropdowns dynamically
function populateSelectors() {
    // 1. Assign Kit Select (Only Available kits)
    const assignKitSelect = document.getElementById('assign-kit-select');
    if (assignKitSelect) {
        const availableKits = allKits.filter(k => k.status === 'AVAILABLE');
        if (availableKits.length === 0) {
            assignKitSelect.innerHTML = '<option value="">No Available Kits</option>';
        } else {
            assignKitSelect.innerHTML = '<option value="">Choose a kit...</option>' + 
                availableKits.map(k => `<option value="${k.serialNumber}">${k.serialNumber} - ${k.kitType}</option>`).join('');
        }
    }
    
    // 2. Log Kit Select (Only Dispatched kits for testers, or let them see all dispatched)
    const logKitSelect = document.getElementById('log-kit-select');
    if (logKitSelect) {
        const dispatchedKits = allKits.filter(k => k.status === 'DISPATCHED');
        if (dispatchedKits.length === 0) {
            logKitSelect.innerHTML = '<option value="">No Dispatched Kits</option>';
        } else {
            logKitSelect.innerHTML = '<option value="">Choose a kit...</option>' + 
                dispatchedKits.map(k => `<option value="${k.serialNumber}">${k.serialNumber} (${k.assignedPoint})</option>`).join('');
        }
    }
}

// Kit change handler on logging form
function onLogKitSelect() {
    const select = document.getElementById('log-kit-select');
    const pointInput = document.getElementById('log-point-name');
    if (!select || !pointInput) return;
    
    const serial = select.value;
    const kit = allKits.find(k => k.serialNumber === serial);
    
    if (kit) {
        pointInput.value = kit.assignedPoint || '';
    } else {
        pointInput.value = '';
    }
}

// Update Top level overview statistics
function updateMetrics() {
    document.getElementById('stat-total-kits').textContent = allKits.length;
    
    const dispatched = allKits.filter(k => k.status === 'DISPATCHED').length;
    document.getElementById('stat-dispatched-kits').textContent = dispatched;
    
    // Map point to its latest test log status
    const latestLogsByPoint = {};
    const sorted = [...allLogs].sort((a, b) => new Date(a.testDate) - new Date(b.testDate));
    for (const log of sorted) {
        latestLogsByPoint[log.deliveryPointName] = log;
    }
    
    let contaminated = 0;
    let safe = 0;
    
    for (const point in latestLogsByPoint) {
        const log = latestLogsByPoint[point];
        if (log.contaminationStatus === 'CONTAMINATED') {
            contaminated++;
        } else if (log.contaminationStatus === 'SAFE') {
            safe++;
        }
    }
    
    document.getElementById('stat-contaminated-points').textContent = contaminated;
    document.getElementById('stat-safe-points').textContent = safe;
}

// Render Overview Map/Points Monitor List
function renderOverviewTable() {
    const tbody = document.getElementById('body-overview-points');
    if (!tbody) return;
    
    // Find latest log for each point
    const latestLogsByPoint = {};
    const sorted = [...allLogs].sort((a, b) => new Date(a.testDate) - new Date(b.testDate));
    for (const log of sorted) {
        latestLogsByPoint[log.deliveryPointName] = log;
    }
    
    const points = Object.keys(latestLogsByPoint);
    if (points.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: var(--text-muted);">No delivery points logged yet.</td></tr>';
        return;
    }
    
    tbody.innerHTML = points.map(pointName => {
        const log = latestLogsByPoint[pointName];
        let badgeClass = 'badge-success';
        if (log.contaminationStatus === 'BORDERLINE') badgeClass = 'badge-warning';
        if (log.contaminationStatus === 'CONTAMINATED') badgeClass = 'badge-danger';
        
        return `
            <tr>
                <td><strong>${log.deliveryPointName}</strong></td>
                <td>${log.deliveryPointType}</td>
                <td><code style="color:var(--accent-color);">${log.kitSerialNumber}</code></td>
                <td>${formatDate(log.testDate)}</td>
                <td><span class="badge ${badgeClass}">${log.contaminationStatus}</span></td>
            </tr>
        `;
    }).join('');
}

// Render Kit Registry
function renderKitsTable() {
    const tbody = document.getElementById('body-kits-table');
    if (!tbody) return;
    
    const filterStatus = document.getElementById('filter-kit-status').value;
    
    let kits = allKits;
    if (filterStatus) {
        kits = kits.filter(k => k.status === filterStatus);
    }
    
    if (kits.length === 0) {
        tbody.innerHTML = '<tr><td colspan="6" style="text-align: center; color: var(--text-muted);">No kits matched filter.</td></tr>';
        return;
    }
    
    tbody.innerHTML = kits.map(k => {
        let badgeClass = 'badge-info';
        if (k.status === 'DISPATCHED') badgeClass = 'badge-warning';
        if (k.status === 'USED') badgeClass = 'badge-success';
        if (k.status === 'EXPIRED') badgeClass = 'badge-danger';
        
        return `
            <tr>
                <td><code style="color: var(--accent-color); font-weight:700;">${k.serialNumber}</code></td>
                <td>${k.kitType}</td>
                <td>${k.pathogenTested}</td>
                <td>${k.assignedPoint || '<span style="color:var(--text-muted); font-style:italic;">None</span>'}</td>
                <td>${formatDate(k.createdDate)}</td>
                <td><span class="badge ${badgeClass}">${k.status}</span></td>
            </tr>
        `;
    }).join('');
}

// Render Logs List
function renderLogsTable() {
    const tbody = document.getElementById('body-logs-table');
    if (!tbody) return;
    
    const searchVal = document.getElementById('search-log-point').value.toLowerCase().trim();
    const filterStatus = document.getElementById('filter-log-status').value;
    
    let logs = allLogs;
    if (searchVal) {
        logs = logs.filter(l => l.deliveryPointName.toLowerCase().includes(searchVal));
    }
    if (filterStatus) {
        logs = logs.filter(l => l.contaminationStatus === filterStatus);
    }
    
    // Sort descending by date
    logs.sort((a,b) => new Date(b.testDate) - new Date(a.testDate));
    
    if (logs.length === 0) {
        tbody.innerHTML = '<tr><td colspan="8" style="text-align: center; color: var(--text-muted);">No log files found matching filters.</td></tr>';
        return;
    }
    
    tbody.innerHTML = logs.map(l => {
        let badgeClass = 'badge-success';
        if (l.contaminationStatus === 'BORDERLINE') badgeClass = 'badge-warning';
        if (l.contaminationStatus === 'CONTAMINATED') badgeClass = 'badge-danger';
        
        return `
            <tr>
                <td><code style="color: var(--text-muted); font-size: 0.8rem;">${l.logId}</code></td>
                <td><strong>${l.deliveryPointName}</strong></td>
                <td>${l.deliveryPointType}</td>
                <td>${l.testerName}</td>
                <td>${formatDate(l.testDate)}</td>
                <td>${l.incubationPeriod}h</td>
                <td>${l.pathogenDetected ? '🚨 POSITIVE' : '🟢 Negative'}</td>
                <td><span class="badge ${badgeClass}">${l.contaminationStatus}</span></td>
            </tr>
        `;
    }).join('');
}

// Render Recent Activities list
function renderRecentActivity() {
    const listEl = document.getElementById('list-recent-activity');
    if (!listEl) return;
    
    let activities = [];
    for (const kit of allKits) {
        activities.push({
            text: `Kit ${kit.serialNumber} (${kit.kitType}) was registered`,
            time: new Date(kit.createdDate),
            icon: '🧪'
        });
        if (kit.assignedPoint) {
            activities.push({
                text: `Kit ${kit.serialNumber} was dispatched to ${kit.assignedPoint}`,
                time: new Date(kit.createdDate),
                icon: '🚚'
            });
        }
    }
    for (const log of allLogs) {
        let statusEmoji = log.contaminationStatus === 'SAFE' ? '🛡️' : (log.contaminationStatus === 'BORDERLINE' ? '⚠️' : '🚨');
        activities.push({
            text: `${statusEmoji} Contamination check logged for ${log.deliveryPointName} (${log.contaminationStatus})`,
            time: new Date(log.testDate),
            icon: '📋'
        });
    }
    
    // Sort descending
    activities.sort((a, b) => b.time - a.time);
    
    const topActivities = activities.slice(0, 5);
    if (topActivities.length === 0) {
        listEl.innerHTML = '<div style="text-align: center; color: var(--text-muted); font-size: 0.88rem; padding: 20px 0;">No activities logged yet.</div>';
        return;
    }
    
    listEl.innerHTML = topActivities.map(act => `
        <div class="activity-item">
            <div class="activity-icon">${act.icon}</div>
            <div class="activity-body">
                <span class="activity-text">${act.text}</span>
                <span class="activity-time">${formatDate(act.time)}</span>
            </div>
        </div>
    `).join('');
}

// Analytics calculations
function renderAnalytics() {
    // 1. Pathogen breakdown percentage
    const contaminatedLogs = allLogs.filter(l => l.contaminationStatus === 'CONTAMINATED');
    const totalContaminated = contaminatedLogs.length;
    
    let ecCount = 0;
    let salCount = 0;
    
    for (const l of contaminatedLogs) {
        const remark = l.visualRemarks.toLowerCase() + " " + l.recommendations.toLowerCase();
        if (remark.includes('coli') || remark.includes('coliform') || l.pathogenDetected) {
            ecCount++;
        }
        if (remark.includes('salmonella') || remark.includes('vibrio') || remark.includes('cholera')) {
            salCount++;
        }
    }
    
    // Compute percentages
    const ecPercent = totalContaminated > 0 ? Math.round((ecCount / totalContaminated) * 100) : 0;
    const salPercent = totalContaminated > 0 ? Math.round((salCount / totalContaminated) * 100) : 0;
    
    const textEc = document.getElementById('stat-percent-ec');
    const textSal = document.getElementById('stat-percent-salmonella');
    const progressEc = document.getElementById('progress-ec');
    const progressSal = document.getElementById('progress-salmonella');
    
    if (textEc) textEc.textContent = `${ecPercent}%`;
    if (textSal) textSal.textContent = `${salPercent}%`;
    if (progressEc) progressEc.style.width = `${ecPercent}%`;
    if (progressSal) progressSal.style.width = `${salPercent}%`;
    
    // 2. Source Safety Index list (By Source Type)
    const listIndex = document.getElementById('list-source-safety-index');
    if (!listIndex) return;
    
    const logsByType = {};
    for (const log of allLogs) {
        if (!logsByType[log.deliveryPointType]) {
            logsByType[log.deliveryPointType] = [];
        }
        logsByType[log.deliveryPointType].push(log);
    }
    
    const types = Object.keys(logsByType);
    if (types.length === 0) {
        listIndex.innerHTML = '<div style="text-align: center; color: var(--text-muted); font-size: 0.88rem; padding: 20px 0;">No testing analytical metrics found.</div>';
        return;
    }
    
    listIndex.innerHTML = types.map(type => {
        const typeLogs = logsByType[type];
        const safeLogs = typeLogs.filter(l => l.contaminationStatus === 'SAFE').length;
        const score = Math.round((safeLogs / typeLogs.length) * 100);
        
        let scoreColor = 'var(--danger-color)';
        if (score >= 80) scoreColor = 'var(--success-color)';
        else if (score >= 50) scoreColor = 'var(--warning-color)';
        
        return `
            <div>
                <div style="display: flex; justify-content: space-between; font-size: 0.85rem; margin-bottom: 4px;">
                    <span>${type} (${typeLogs.length} tests)</span>
                    <span style="color: ${scoreColor}; font-weight:700;">${score}% Safe</span>
                </div>
                <div style="height: 6px; width: 100%; background: var(--bg-primary); border-radius: 3px; overflow: hidden;">
                    <div style="height: 100%; width: ${score}%; background: ${scoreColor}; transition: width 0.4s ease;"></div>
                </div>
            </div>
        `;
    }).join('');
}

// Recommendation calculation engine
function updateSafetyAssessment() {
    const checkPathogen = document.getElementById('check-pathogen-detected');
    const selectStatus = document.getElementById('log-safety-status');
    const textRecom = document.getElementById('log-recommendations');
    const meter = document.getElementById('safety-meter-indicator');
    
    if (!selectStatus || !textRecom || !meter) return;
    
    let isPathogenDetected = checkPathogen ? checkPathogen.checked : false;
    
    if (isPathogenDetected) {
        selectStatus.value = 'CONTAMINATED';
    }
    
    let status = selectStatus.value;
    
    meter.className = 'status-meter-fill';
    
    if (status === 'SAFE') {
        meter.classList.add('safe');
        textRecom.value = "SAFETY CLEAR: Delivery point tests negative for bacteriological contamination. Action: Resign to regular surveillance schedule.";
    } else if (status === 'BORDERLINE') {
        meter.classList.add('borderline');
        textRecom.value = "CAUTION: Micro-turbidity or high incubation reactivity noted. Action: Clean outlet faucet with chlorine wipes. Filter or boil drinking water prior to consumption. Retest soon.";
    } else if (status === 'CONTAMINATED') {
        meter.classList.add('contaminated');
        textRecom.value = "CRITICAL OUTBREAK DETECTED: Pathogen presence active. Action: Discontinue raw usage immediately! Boil drinking supplies for 1-3 mins. Flash disinfect reservoirs with chlorine. Conduct pipeline inspection.";
    }
}

// Actions Submission handlers
async function handleCreateKit(event) {
    event.preventDefault();
    const typeSelect = document.getElementById('kit-type-select');
    const pathogenInput = document.getElementById('pathogen-targets');
    if (!typeSelect || !pathogenInput) return;
    
    const type = typeSelect.value;
    const pathogen = pathogenInput.value.trim();
    
    try {
        await API.createKit(type, pathogen);
        showToast('Testing kit generated successfully!', 'success');
        pathogenInput.value = '';
        refreshData();
    } catch (e) {
        showToast('Creation failed: ' + e.message, 'error');
    }
}

async function handleAssignKit(event) {
    event.preventDefault();
    const kitSelect = document.getElementById('assign-kit-select');
    const pointInput = document.getElementById('assign-delivery-point');
    if (!kitSelect || !pointInput) return;
    
    const serial = kitSelect.value;
    const point = pointInput.value.trim();
    
    if (!serial) {
        showToast('Please select a kit', 'error');
        return;
    }
    
    try {
        await API.assignKit(serial, point);
        showToast(`Kit ${serial} dispatched to ${point}`, 'success');
        pointInput.value = '';
        refreshData();
    } catch (e) {
        showToast('Dispatch failed: ' + e.message, 'error');
    }
}

async function handleLogTest(event) {
    event.preventDefault();
    const kitSelect = document.getElementById('log-kit-select');
    const pointInput = document.getElementById('log-point-name');
    const typeSelect = document.getElementById('log-point-type');
    const incubationInput = document.getElementById('log-incubation');
    const remarksInput = document.getElementById('log-remarks');
    const checkPathogen = document.getElementById('check-pathogen-detected');
    const statusSelect = document.getElementById('log-safety-status');
    const recomInput = document.getElementById('log-recommendations');
    
    if (!kitSelect || !pointInput || !typeSelect || !incubationInput || !remarksInput || !statusSelect) return;
    
    const serial = kitSelect.value;
    if (!serial) {
        showToast('Please choose a valid testing kit serial', 'error');
        return;
    }
    
    const user = JSON.parse(localStorage.getItem('currentUser'));
    const testerName = user ? user.name : 'Unknown Tester';
    
    const logData = {
        kitSerialNumber: serial,
        deliveryPointName: pointInput.value,
        deliveryPointType: typeSelect.value,
        testerName: testerName,
        incubationPeriod: incubationInput.value,
        pathogenDetected: checkPathogen ? checkPathogen.checked.toString() : 'false',
        contaminationStatus: statusSelect.value,
        recommendations: recomInput ? recomInput.value : '',
        visualRemarks: remarksInput.value
    };
    
    try {
        await API.createLog(logData);
        showToast('Contamination log sheet saved!', 'success');
        
        // Reset form
        remarksInput.value = '';
        if (checkPathogen) checkPathogen.checked = false;
        statusSelect.value = 'SAFE';
        updateSafetyAssessment();
        
        refreshData();
    } catch (e) {
        showToast('Failed to log test: ' + e.message, 'error');
    }
}

// Table Filters
function filterKits() {
    renderKitsTable();
}

function filterLogs() {
    renderLogsTable();
}
