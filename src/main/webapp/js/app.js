/**
 * 课堂点名系统 - Vue.js 3 前端应用
 */
var API_BASE = '';

/**
 * API Fetch 封装 — 带自动重试机制
 * 解决 SQL Server 空闲连接断开导致的偶发请求失败：
 *   - 网络错误 / 5xx 响应 → 自动重试 1 次（间隔 500ms）
 *   - 4xx 响应（如 401 未登录）→ 不重试，直接返回
 */
async function apiFetch(url, options) {
    var maxRetries = 1;
    var lastError = null;
    for (var attempt = 0; attempt <= maxRetries; attempt++) {
        try {
            var res = await fetch(url, options);
            // 5xx 服务端错误 → 可重试
            if (res.status >= 500 && attempt < maxRetries) {
                lastError = new Error('Server error ' + res.status);
                await new Promise(function(r) { setTimeout(r, 500); });
                continue;
            }
            return res;
        } catch (e) {
            lastError = e;
            if (attempt < maxRetries) {
                console.warn('[apiFetch] 请求失败，500ms 后重试 (attempt ' + (attempt+1) + '):', e.message);
                await new Promise(function(r) { setTimeout(r, 500); });
            }
        }
    }
    throw lastError;
}

var app = Vue.createApp({
    data: function() {
        return {
            currentTab: 'dashboard',
            currentUser: null,
            // Auth
            showAuthModal: false,
            authMode: 'login',       // 'login' | 'register'
            authError: '',
            authSuccess: '',
            authLoading: false,
            loginForm: { username: '', password: '' },
            registerForm: { username: '', phone: '', password: '' },
            // Dashboard
            overview: { totalStudents: 0, totalCalls: 0, totalAnswers: 0, averageAnswerRate: '0%', neverCalledCount: 0 },
            recentRecords: [],
            // Students
            students: [],
            selectedIds: [],
            showStudentModal: false,
            editingStudent: null,
            studentForm: { studentNo: '', name: '', className: '' },
            showImportModal: false,
            importModalData: { count: 0, skippedCount: 0, skippedNos: [], headerError: '' },
            // Roll Call (Orbital)
            rollCallState: 'idle',
            selectedStudent: null,
            rollCallMsg: '',
            orbitalPlanets: [],
            orbitalAngle: 0,
            // Stats
            ranking: [],
            chartInstance: null,
            // Toast
            toast: null
        };
    },

    computed: {
        isAllSelected: function() {
            return this.students.length > 0 && this.selectedIds.length === this.students.length;
        }
    },

    methods: {
        // ==================== Auth ====================
        checkAuth: async function() {
            try {
                var res = await apiFetch(API_BASE + '/api/auth/status');
                var data = await res.json();
                if (data.code === 0) {
                    this.currentUser = data.data;
                    this.loadDashboard();
                }
                // else: stays null → login screen shown
            } catch (e) {
                // stays null → login screen shown
            }
        },

        switchAuthMode: function(mode) {
            this.authMode = mode;
            this.authError = '';
            this.authSuccess = '';
        },

        openAuth: function() {
            this.showAuthModal = true;
            this.authError = '';
            this.authSuccess = '';
        },

        closeAuth: function() {
            this.showAuthModal = false;
        },

        doLogin: async function() {
            var username = this.loginForm.username.trim();
            var password = this.loginForm.password;
            if (!username || !password) { this.authError = '请输入用户名和密码'; return; }
            this.authLoading = true;
            this.authError = '';
            try {
                var res = await apiFetch(API_BASE + '/api/auth/login', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ username: username, password: password })
                });
                var data = await res.json();
                if (data.code === 0) {
                    this.currentUser = data.data.user;
                    this.authSuccess = '';
                    this.loginForm = { username: '', password: '' };
                    this.loadDashboard();
                } else {
                    this.authError = data.msg || '登录失败';
                }
            } catch (e) {
                this.authError = '网络错误，请检查服务器是否运行';
            }
            this.authLoading = false;
        },

        doRegister: async function() {
            var username = this.registerForm.username.trim();
            var phone = this.registerForm.phone.trim();
            var password = this.registerForm.password;
            if (!username) { this.authError = '请输入用户名'; return; }
            if (!password || password.length < 4) { this.authError = '密码至少4位'; return; }
            this.authLoading = true;
            this.authError = '';
            try {
                var res = await apiFetch(API_BASE + '/api/auth/register', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ username: username, phone: phone, password: password })
                });
                var data = await res.json();
                if (data.code === 0) {
                    this.authSuccess = '注册成功！请切换到"密码登录"标签登录';
                    this.registerForm = { username: '', phone: '', password: '' };
                    this.authMode = 'login';
                } else {
                    this.authError = data.msg || '注册失败';
                }
            } catch (e) {
                this.authError = '网络错误，请检查服务器是否运行';
            }
            this.authLoading = false;
        },

        logout: async function() {
            try {
                await apiFetch(API_BASE + '/api/auth/logout', { method: 'POST' });
            } catch (e) {}
            this.currentUser = null;
            this.currentTab = 'dashboard';
            this.showAuthModal = false;
        },

        // ==================== Navigation ====================
        switchTab: function(tab) {
            this.currentTab = tab;
            if (tab === 'dashboard') { this.loadDashboard(); }
            else if (tab === 'students') { this.loadStudents(); }
            else if (tab === 'stats') { this.loadStats(); }
        },

        // ==================== Toast ====================
        showToast: function(msg, type) {
            type = type || 'success';
            this.toast = { msg: msg, type: type };
            var self = this;
            setTimeout(function() { self.toast = null; }, 3000);
        },

        // ==================== Dashboard ====================
        loadDashboard: async function() {
            try {
                var results = await Promise.all([
                    apiFetch(API_BASE + '/api/stats/overview'),
                    apiFetch(API_BASE + '/api/rollcall/records?limit=10')
                ]);
                if (results[0].status === 401) { this.currentUser = null; return; }
                var overData = await results[0].json();
                var recData = await results[1].json();
                if (overData.code === 0) this.overview = overData.data;
                if (recData.code === 0) this.recentRecords = recData.data;
            } catch (e) {
                console.error('Dashboard load error:', e);
            }
        },

        // ==================== Students ====================
        loadStudents: async function() {
            try {
                var res = await apiFetch(API_BASE + '/api/students');
                var data = await res.json();
                if (data.code === 0) this.students = data.data;
            } catch (e) {
                console.error('Load students error:', e);
            }
        },

        openAddStudent: function() {
            this.editingStudent = null;
            this.studentForm = { studentNo: '', name: '', className: '' };
            this.showStudentModal = true;
        },

        openEditStudent: function(s) {
            this.editingStudent = s;
            this.studentForm = { studentNo: s.studentNo, name: s.name, className: s.className };
            this.showStudentModal = true;
        },

        saveStudent: async function() {
            if (!this.studentForm.studentNo || !this.studentForm.name) {
                this.showToast('学号和姓名不能为空', 'error');
                return;
            }
            var url = API_BASE + '/api/students';
            var method = this.editingStudent ? 'PUT' : 'POST';
            var body = this.editingStudent
                ? { id: this.editingStudent.id, studentNo: this.studentForm.studentNo, name: this.studentForm.name, className: this.studentForm.className }
                : this.studentForm;

            try {
                var res = await apiFetch(url, {
                    method: method,
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify(body)
                });
                var data = await res.json();
                if (data.code === 0) {
                    this.showToast(data.msg || '操作成功');
                    this.showStudentModal = false;
                    this.loadStudents();
                    this.loadDashboard();
                } else {
                    this.showToast(data.msg || '操作失败', 'error');
                }
            } catch (e) {
                this.showToast('网络错误', 'error');
            }
        },

        deleteStudent: async function(id) {
            if (!confirm('确定要删除该学生吗？')) return;
            try {
                var res = await apiFetch(API_BASE + '/api/students?id=' + id, { method: 'DELETE' });
                var data = await res.json();
                if (data.code === 0) {
                    this.showToast('删除成功');
                    this.loadStudents();
                    this.loadDashboard();
                } else {
                    this.showToast(data.msg || '删除失败', 'error');
                }
            } catch (e) {
                this.showToast('网络错误', 'error');
            }
        },

        importExcel: async function(e) {
            var file = e.target.files[0];
            if (!file) return;
            if (!file.name.endsWith('.xlsx') && !file.name.endsWith('.xls')) {
                this.showToast('仅支持 .xlsx 或 .xls 文件', 'error');
                return;
            }
            var formData = new FormData();
            formData.append('file', file);

            try {
                var res = await apiFetch(API_BASE + '/api/students/import', {
                    method: 'POST',
                    body: formData
                });
                var data = await res.json();
                if (data.code === 0) {
                    var result = data.data;
                    this.importModalData = {
                        count: result.count || 0,
                        skippedCount: result.skippedCount || 0,
                        skippedNos: result.skippedNos || [],
                        headerError: result.headerError || ''
                    };
                    this.showImportModal = true;
                    if (result.skippedCount > 0) {
                        this.showToast('导入完成：' + result.count + ' 人成功，' + result.skippedCount + ' 人学号不符合要求', 'warn');
                    } else {
                        this.showToast('成功导入 ' + result.count + ' 名学生');
                    }
                    e.target.value = '';
                    this.loadStudents();
                    this.loadDashboard();
                } else {
                    // Check for header error
                    var errData = data.data;
                    if (errData && errData.headerError) {
                        this.importModalData = {
                            count: 0,
                            skippedCount: 0,
                            skippedNos: [],
                            headerError: errData.headerError
                        };
                        this.showImportModal = true;
                    }
                    this.showToast(data.msg || '导入失败', 'error');
                }
            } catch (err) {
                this.showToast('网络错误', 'error');
            }
        },

        // ==================== Selection & Batch Delete ====================
        toggleSelectAll: function() {
            if (this.isAllSelected) {
                this.selectedIds = [];
            } else {
                this.selectedIds = this.students.map(function(s) { return s.id; });
            }
        },

        toggleSelect: function(id) {
            var idx = this.selectedIds.indexOf(id);
            if (idx >= 0) {
                this.selectedIds.splice(idx, 1);
            } else {
                this.selectedIds.push(id);
            }
        },

        autoSelectNeverCalled: function() {
            var self = this;
            this.selectedIds = this.students
                .filter(function(s) { return s.totalCalled === 0; })
                .map(function(s) { return s.id; });
            if (this.selectedIds.length === 0) {
                this.showToast('没有未被点名的学生', 'error');
            } else {
                this.showToast('已选择 ' + this.selectedIds.length + ' 名未点名过的学生');
            }
        },

        clearSelection: function() {
            this.selectedIds = [];
        },

        batchDelete: async function() {
            if (this.selectedIds.length === 0) {
                this.showToast('请先选择要删除的学生', 'error');
                return;
            }
            if (!confirm('确定要删除选中的 ' + this.selectedIds.length + ' 名学生吗？此操作不可恢复！')) return;
            try {
                var res = await apiFetch(API_BASE + '/api/students/batch', {
                    method: 'DELETE',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ ids: this.selectedIds })
                });
                var data = await res.json();
                if (data.code === 0) {
                    this.showToast(data.msg || '批量删除成功');
                    this.selectedIds = [];
                    this.loadStudents();
                    this.loadDashboard();
                } else {
                    this.showToast(data.msg || '批量删除失败', 'error');
                }
            } catch (e) {
                this.showToast('网络错误', 'error');
            }
        },

        // ==================== Orbital Roll Call ====================
        doRollCall: function() {
            if (this.rollCallState === 'spinning') return;
            if (this.students.length === 0) {
                this.showToast('暂无学生数据，请先添加学生', 'error');
                return;
            }

            this.rollCallState = 'spinning';
            this.selectedStudent = null;
            this.rollCallMsg = '';

            // Build planet ring from students (max 30 visible)
            var self = this;
            var pool = this.students.slice();
            // Shuffle pool for visual variety
            for (var i = pool.length - 1; i > 0; i--) {
                var j = Math.floor(Math.random() * (i + 1));
                var tmp = pool[i]; pool[i] = pool[j]; pool[j] = tmp;
            }
            this.orbitalPlanets = pool.slice(0, 30).map(function(s) { return s.name; });

            // Animate: fast spin → decelerate → stop
            var duration = 2800 + Math.random() * 1200; // 2.8-4s spin
            var startTime = performance.now();
            var totalRotations = 10 + Math.random() * 10; // 10-20 full rotations
            this.orbitalAngle = 0;

            function animateSpin(now) {
                var elapsed = now - startTime;
                var progress = Math.min(elapsed / duration, 1.0);
                // easeOutQuart: fast start → slow stop
                var eased = 1 - Math.pow(1 - progress, 4);
                self.orbitalAngle = eased * totalRotations * 360;

                if (progress < 1.0) {
                    requestAnimationFrame(animateSpin);
                } else {
                    // Animation complete → fetch result
                    self.finishRollCall();
                }
            }
            requestAnimationFrame(animateSpin);
        },

        finishRollCall: async function() {
            try {
                var res = await apiFetch(API_BASE + '/api/rollcall', { method: 'POST' });
                var data = await res.json();
                if (data.code === 0) {
                    this.selectedStudent = data.data.student;
                    this.rollCallMsg = data.data.message;
                    this.rollCallState = 'result';
                    this.showToast(data.data.message);
                    this.loadDashboard();
                } else {
                    this.rollCallState = 'idle';
                    this.selectedStudent = null;
                    this.showToast(data.msg || '点名失败', 'error');
                }
            } catch (e) {
                this.rollCallState = 'idle';
                this.showToast('网络错误', 'error');
            }
        },

        markAnswer: async function(answered) {
            if (!this.selectedStudent || this.rollCallState !== 'result') return;
            try {
                await apiFetch(API_BASE + '/api/rollcall/answer', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ studentId: this.selectedStudent.id, answered: answered })
                });
            } catch (e) {
                // silent
            }
            this.rollCallState = 'idle';
            this.selectedStudent = null;
            this.loadDashboard();
            if (this.currentTab === 'stats') this.loadStats();
        },

        // ==================== Stats ====================
        loadStats: async function() {
            try {
                var results = await Promise.all([
                    apiFetch(API_BASE + '/api/stats/ranking'),
                    apiFetch(API_BASE + '/api/stats/chart')
                ]);
                var rankData = await results[0].json();
                var chartData = await results[1].json();
                if (rankData.code === 0) this.ranking = rankData.data;
                if (chartData.code === 0) {
                    var self = this;
                    this.$nextTick(function() { self.renderChart(chartData.data); });
                }
            } catch (e) {
                console.error('Stats load error:', e);
            }
        },

        renderChart: function(data) {
            var container = document.getElementById('chartContainer');
            if (!container) return;
            if (!this.chartInstance) {
                this.chartInstance = echarts.init(container);
            }
            var option = {
                backgroundColor: 'transparent',
                title: { text: '学生回答率统计', left: 'center', textStyle: { fontSize: 14, color: '#c8d2e1' } },
                tooltip: { trigger: 'axis' },
                legend: { data: ['点名次数', '回答次数'], bottom: 0, textStyle: { color: '#a0afc8' } },
                grid: { left: '3%', right: '4%', bottom: '12%', containLabel: true },
                xAxis: {
                    type: 'category',
                    data: data.names,
                    axisLabel: { rotate: 30, fontSize: 11, color: '#a0afc8' },
                    axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } },
                    axisTick: { lineStyle: { color: 'rgba(255,255,255,0.1)' } }
                },
                yAxis: {
                    type: 'value', name: '次数',
                    nameTextStyle: { color: '#a0afc8' },
                    axisLabel: { color: '#a0afc8' },
                    splitLine: { lineStyle: { color: 'rgba(255,255,255,0.06)' } },
                    axisLine: { lineStyle: { color: 'rgba(255,255,255,0.1)' } }
                },
                series: [
                    {
                        name: '点名次数', type: 'bar',
                        data: data.calledCounts,
                        itemStyle: { color: '#4da8ff', borderRadius: [4, 4, 0, 0] }
                    },
                    {
                        name: '回答次数', type: 'bar',
                        data: data.answeredCounts,
                        itemStyle: { color: '#4ade80', borderRadius: [4, 4, 0, 0] }
                    }
                ]
            };
            this.chartInstance.setOption(option, true);
            var self = this;
            window.addEventListener('resize', function() { if (self.chartInstance) self.chartInstance.resize(); });
        },

        formatRate: function(val) {
            if (val == null) return '0.0%';
            var v = typeof val === 'string' ? parseFloat(val) : val;
            return (v * 100).toFixed(1) + '%';
        },

        formatPct: function(val) {
            if (val == null) return '0.0%';
            if (typeof val === 'string') return val;
            return (val * 100).toFixed(1) + '%';
        },

        formatTime: function(t) {
            if (!t) return '';
            return t.replace('T', ' ').substring(0, 19);
        }
    },

    mounted: function() {
        this.checkAuth();
        var self = this;
        window.addEventListener('resize', function() {
            if (self.chartInstance) self.chartInstance.resize();
        });
    },

    beforeUnmount: function() {
        if (this.chartInstance) {
            this.chartInstance.dispose();
            this.chartInstance = null;
        }
    }
});

app.mount('#app');
