document.addEventListener('DOMContentLoaded', function () {

	// Ctrl+K focuses the search field
	var search = document.getElementById('globalSearch');
	if (search) {
		document.addEventListener('keydown', function (e) {
			if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
				e.preventDefault();
				search.focus();
			}
		});
	}

	// Dynamic document lines
	var addBtn = document.getElementById('addLigne');
	if (addBtn) {
		addBtn.addEventListener('click', function () {
			var container = document.getElementById('lignesContainer');
			var template = document.getElementById('ligneTemplate');
			if (container && template) {
				container.appendChild(template.content.cloneNode(true));
				reindex();
			}
		});
	}

	document.addEventListener('click', function (e) {
		if (e.target.closest('.remove-ligne')) {
			var row = e.target.closest('.ligne-row');
			if (row) {
				row.remove();
				reindex();
			}
		}
	});

	function reindex() {
		var rows = document.querySelectorAll('#lignesContainer .ligne-row');
		if (rows.length === 1) {
			// keep at least one line, do not allow removal of the last via button
		}
	}
});