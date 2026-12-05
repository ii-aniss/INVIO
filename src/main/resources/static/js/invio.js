document.addEventListener('DOMContentLoaded', function () {

	// Stamp current date/time in print header
	var printDates = document.querySelectorAll('.print-date-now');
	if (printDates.length) {
		var nowStr = new Intl.DateTimeFormat('fr-FR', {
			dateStyle: 'long',
			timeStyle: 'short'
		}).format(new Date());
		printDates.forEach(function (el) {
			el.textContent = 'Imprimé le ' + nowStr;
		});
	}

	// Ensure active sidebar link always reflects current URL path
	var navLinks = document.querySelectorAll('.sidebar .nav-link[href]');
	if (navLinks.length) {
		var path = window.location.pathname;
		var hasActive = Array.from(navLinks).some(function (l) {
			return l.classList.contains('active');
		});
		if (!hasActive) {
			var bestMatch = null;
			navLinks.forEach(function (link) {
				var href = link.getAttribute('href');
				if (!href) return;
				if (href === '/' && path === '/') {
					bestMatch = link;
				} else if (href !== '/' && (path === href || path.indexOf(href + '/') === 0)) {
					if (!bestMatch || href.length > bestMatch.getAttribute('href').length) {
						bestMatch = link;
					}
				}
			});
			if (bestMatch) {
				bestMatch.classList.add('active');
			}
		}
	}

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

	// Empty-state reconciliation: never show an empty slip next to real rows
	function countVisibleRows(table) {
		return Array.prototype.filter.call(table.querySelectorAll('tbody tr'), function (row) {
			return row.style.display !== 'none' && !row.hidden;
		}).length;
	}

	function syncEmptyState(panel) {
		if (!panel) return;
		var empty = panel.querySelector('[data-empty-state]');
		if (!empty) return;
		var table = panel.querySelector('table.invio-table');
		if (table && table.querySelectorAll('tbody tr').length > 0) {
			empty.hidden = true;
		}
	}

	function syncFilterEmpty(panel) {
		if (!panel) return;
		var table = panel.querySelector('table.invio-table');
		if (!table) return;
		var total = table.querySelectorAll('tbody tr').length;
		var visible = countVisibleRows(table);
		var note = panel.querySelector('.filter-empty-note');

		if (total > 0 && visible === 0) {
			if (!note) {
				note = document.createElement('div');
				note.className = 'empty filter-empty-note';
				note.textContent = 'Aucun résultat pour ce filtre.';
				var wrap = panel.querySelector('.table-wrap');
				if (wrap && wrap.parentNode) {
					wrap.parentNode.insertBefore(note, wrap.nextSibling);
				} else {
					panel.appendChild(note);
				}
			}
			note.hidden = false;
		} else if (note) {
			note.hidden = true;
		}
	}

	function syncAllEmptyStates() {
		document.querySelectorAll('.panel').forEach(function (panel) {
			syncEmptyState(panel);
			syncFilterEmpty(panel);
		});
	}

	syncAllEmptyStates();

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
				syncEmptyState(lowStockPanel);
				syncFilterEmpty(lowStockPanel);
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
				syncEmptyState(docsPanel);
				syncFilterEmpty(docsPanel);
			});
		});
	}

	// Stock etat filter tabs
	var stockTabs = document.querySelectorAll('[data-stock-filter]');
	var stockPanel = document.getElementById('stockPanel');
	if (stockTabs.length && stockPanel) {
		stockTabs.forEach(function (tab) {
			tab.addEventListener('click', function () {
				var target = tab.getAttribute('data-stock-filter');
				stockTabs.forEach(function (t) { t.classList.remove('active'); });
				tab.classList.add('active');
				stockPanel.querySelectorAll('tbody tr[data-stock-state]').forEach(function (row) {
					row.style.display = (target === 'all' || target === row.getAttribute('data-stock-state')) ? '' : 'none';
				});
				syncEmptyState(stockPanel);
				syncFilterEmpty(stockPanel);
			});
		});
	}

	// Movements filter tabs
	var mvtTabs = document.querySelectorAll('[data-mvt-filter]');
	var mvtPanel = document.getElementById('mvtPanel');
	if (mvtTabs.length && mvtPanel) {
		mvtTabs.forEach(function (tab) {
			tab.addEventListener('click', function () {
				var target = tab.getAttribute('data-mvt-filter');
				mvtTabs.forEach(function (t) { t.classList.remove('active'); });
				tab.classList.add('active');
				mvtPanel.querySelectorAll('tbody tr[data-mvt-type]').forEach(function (row) {
					row.style.display = (target === 'all' || target === row.getAttribute('data-mvt-type')) ? '' : 'none';
				});
				syncEmptyState(mvtPanel);
				syncFilterEmpty(mvtPanel);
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
