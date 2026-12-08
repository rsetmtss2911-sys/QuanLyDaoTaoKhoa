/**
 * QLDT Khoa - Lưu hàng loạt thay đổi Chương trình Đào tạo (CTĐT) trong 1 khóa (CSP-safe)
 */
(function () {
  'use strict';

  document.addEventListener('DOMContentLoaded', function () {
    var rows = Array.from(document.querySelectorAll('.ctdt-edit-row'));
    var stickyBar = document.getElementById('ctdtBatchStickyBar');
    var summaryEl = document.getElementById('ctdtBatchSummary');
    var saveBtn = document.getElementById('btnCtdtBatchSave');
    var resetBtn = document.getElementById('btnCtdtBatchReset');
    var batchForm = document.getElementById('ctdtBatchForm');
    var batchInputs = document.getElementById('ctdtBatchInputs');

    if (!rows.length || !stickyBar || !batchForm || !batchInputs) return;

    var isSubmitting = false;

    function getRowValues(row) {
      var hkEl = row.querySelector('.ctdt-edit-hk');
      var loaiEl = row.querySelector('.ctdt-edit-loai');
      var khoiEl = row.querySelector('.ctdt-edit-khoi');
      return {
        maMon: row.getAttribute('data-mamon') || '',
        hk: hkEl ? hkEl.value : '',
        loai: loaiEl ? loaiEl.value : '',
        khoi: khoiEl ? khoiEl.value : ''
      };
    }

    function isRowDirty(row) {
      var current = getRowValues(row);
      return current.hk !== (row.getAttribute('data-orig-hk') || '')
        || current.loai !== (row.getAttribute('data-orig-loai') || '')
        || current.khoi !== (row.getAttribute('data-orig-khoi') || '');
    }

    function getDirtyCount() {
      return rows.filter(isRowDirty).length;
    }

    function syncStickyBar() {
      var openRows = rows.filter(function (r) {
        return r.classList.contains('show');
      });
      var dirtyRows = rows.filter(isRowDirty);
      var showBar = openRows.length >= 2 || dirtyRows.length >= 2;

      stickyBar.classList.toggle('d-none', !showBar);

      if (summaryEl) {
        if (dirtyRows.length > 0) {
          summaryEl.textContent = 'Đã thay đổi ' + dirtyRows.length + ' học phần (đang mở ' + openRows.length + ' dòng)';
        } else {
          summaryEl.textContent = 'Đang mở sửa ' + openRows.length + ' học phần — chỉnh thông tin rồi bấm Lưu tất cả';
        }
      }
      if (saveBtn) {
        saveBtn.disabled = dirtyRows.length === 0;
        saveBtn.innerHTML = dirtyRows.length > 0
          ? '<i class="bi bi-floppy2-fill me-1"></i> Lưu tất cả thay đổi (' + dirtyRows.length + ' môn)'
          : '<i class="bi bi-floppy2-fill me-1"></i> Lưu tất cả thay đổi';
      }
    }

    rows.forEach(function (row) {
      row.addEventListener('shown.bs.collapse', syncStickyBar);
      row.addEventListener('hidden.bs.collapse', syncStickyBar);
      row.addEventListener('change', syncStickyBar);
    });

    if (resetBtn) {
      resetBtn.addEventListener('click', function () {
        rows.forEach(function (row) {
          var hkEl = row.querySelector('.ctdt-edit-hk');
          var loaiEl = row.querySelector('.ctdt-edit-loai');
          var khoiEl = row.querySelector('.ctdt-edit-khoi');
          if (hkEl) hkEl.value = row.getAttribute('data-orig-hk') || hkEl.value;
          if (loaiEl) loaiEl.value = row.getAttribute('data-orig-loai') || loaiEl.value;
          if (khoiEl) khoiEl.value = row.getAttribute('data-orig-khoi') || khoiEl.value;
          if (window.bootstrap && window.bootstrap.Collapse && row.classList.contains('show')) {
            bootstrap.Collapse.getOrCreateInstance(row).hide();
          } else {
            row.classList.remove('show');
          }
        });
        syncStickyBar();
      });
    }

    if (saveBtn) {
      saveBtn.addEventListener('click', function () {
        var dirtyRows = rows.filter(isRowDirty);
        if (!dirtyRows.length) return;

        batchInputs.innerHTML = '';
        dirtyRows.forEach(function (row, idx) {
          var vals = getRowValues(row);
          var fields = [
            ['items[' + idx + '].maMon', vals.maMon],
            ['items[' + idx + '].hocKyChuan', vals.hk],
            ['items[' + idx + '].loaiHocPhan', vals.loai],
            ['items[' + idx + '].khoiKienThuc', vals.khoi]
          ];
          fields.forEach(function (pair) {
            var input = document.createElement('input');
            input.type = 'hidden';
            input.name = pair[0];
            input.value = pair[1];
            batchInputs.appendChild(input);
          });
        });

        isSubmitting = true;
        saveBtn.disabled = true;
        saveBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span> Đang lưu...';
        batchForm.submit();
      });
    }

    window.addEventListener('beforeunload', function (e) {
      if (!isSubmitting && getDirtyCount() > 0) {
        e.preventDefault();
        e.returnValue = '';
      }
    });

    syncStickyBar();
  });
})();
