document.addEventListener('DOMContentLoaded', function () {

	// Ctrl+K / Cmd+K focuses global search
	var search = document.getElementById('globalSearch');
	if (search) {
		document.addEventListener('keydown', function (e) {
			if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
				e.preventDefault();
				search.focus();
				search.select();
			}
		});
	}

	// Mobile sidebar offcanvas
	var menuBtn = document.getElementById('menuBtn');
	var sidebar = document.getElementById('sidebar');
	if (menuBtn && sidebar) {
		var overlay = document.createElement('div');
		overlay.className = 'sidebar-overlay';
		document.body.appendChild(overlay);

		function closeMenu() {
			sidebar.classList.remove('open');
			overlay.classList.remove('show');
		}

		menuBtn.addEventListener('click', function () {
			sidebar.classList.add('open');
			overlay.classList.add('show');
		});

		overlay.addEventListener('click', closeMenu);
	}

	// Theme toggle & initial icon sync
	var themeToggle = document.getElementById('themeToggle');
	if (themeToggle) {
		function syncThemeIcon(isLight) {
			var icon = themeToggle.querySelector('i');
			if (icon) {
				icon.className = isLight ? 'bi bi-sun' : 'bi bi-moon';
			}
		}

		syncThemeIcon(document.documentElement.classList.contains('theme-light'));

		themeToggle.addEventListener('click', function () {
			var isLight = document.documentElement.classList.toggle('theme-light');
			localStorage.setItem('invio-theme', isLight ? 'light' : 'dark');
			syncThemeIcon(isLight);
		});
	}

	// Login password visibility toggle
	var togglePwd = document.getElementById('togglePassword');
	var pwdInput = document.getElementById('password');
	if (togglePwd && pwdInput) {
		togglePwd.addEventListener('click', function () {
			var show = pwdInput.type === 'password';
			pwdInput.type = show ? 'text' : 'password';
			var icon = togglePwd.querySelector('i');
			if (icon) {
				icon.className = show ? 'bi bi-eye-slash' : 'bi bi-eye';
			}
		});
	}

	// Dashboard low-stock filter tabs
	var filterTabs = document.querySelectorAll('[data-alert-filter]');
	var lowStockPanel = document.getElementById('lowStockPanel');
	if (filterTabs.length && lowStockPanel) {
		filterTabs.forEach(function (tab) {
			tab.addEventListener('click', function () {
				var target = tab.getAttribute('data-alert-filter');
				filterTabs.forEach(function (t) {
					t.classList.remove('active');
				});
				tab.classList.add('active');

				var rows = lowStockPanel.querySelectorAll('tbody tr[data-alert-state]');
				rows.forEach(function (row) {
					var state = row.getAttribute('data-alert-state');
					row.style.display = (target === 'all' || target === state) ? '' : 'none';
				});
			});
		});
	}

	// Documents list status filter tabs (BL / BS)
	var docTabs = document.querySelectorAll('[data-doc-filter]');
	var docsPanel = document.getElementById('docsPanel');
	if (docTabs.length && docsPanel) {
		docTabs.forEach(function (tab) {
			tab.addEventListener('click', function () {
				var target = tab.getAttribute('data-doc-filter');
				docTabs.forEach(function (t) {
					t.classList.remove('active');
				});
				tab.classList.add('active');

				var rows = docsPanel.querySelectorAll('tbody tr[data-doc-statut]');
				rows.forEach(function (row) {
					var statut = row.getAttribute('data-doc-statut');
					row.style.display = (target === 'all' || target === statut) ? '' : 'none';
				});
			});
		});
	}

	// Dynamic document lines (BL / BS forms)
	var addBtn = document.getElementById('addLigne');
	var container = document.getElementById('lignesContainer');
	var template = document.getElementById('ligneTemplate');
	if (addBtn && container && template) {
		addBtn.addEventListener('click', function () {
			container.appendChild(template.content.cloneNode(true));
		});
	}

	document.addEventListener('click', function (e) {
		var removeBtn = e.target.closest('.remove-ligne');
		if (!removeBtn) {
			return;
		}
		var row = removeBtn.closest('.ligne-row');
		if (!row) {
			return;
		}
		var parent = row.parentElement;
		if (parent && parent.querySelectorAll('.ligne-row').length > 1) {
			row.remove();
		}
	});

});
