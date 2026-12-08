/**
 * QLDT Khoa - Chọn hàng loạt sinh viên đủ điều kiện xét tốt nghiệp (CSP-safe)
 */
(function () {
  'use strict';

  document.addEventListener('DOMContentLoaded', function () {
    var checkAll = document.getElementById('chkAllGraduation');
    var checkboxes = Array.from(document.querySelectorAll('.grad-student-chk'));
    var badge = document.getElementById('gradSelectedBadge');
    var submitBtn = document.getElementById('btnSubmitBatchGrad');
    var form = document.getElementById('batchGraduationForm');

    if (!checkboxes.length || !submitBtn || !form) return;

    function updateState() {
      var selectedCount = checkboxes.filter(function (c) { return c.checked; }).length;
      if (badge) {
        badge.textContent = 'Đã chọn: ' + selectedCount + ' sinh viên';
      }
      submitBtn.disabled = selectedCount === 0;
      if (checkAll) {
        checkAll.checked = selectedCount > 0 && selectedCount === checkboxes.length;
        checkAll.indeterminate = selectedCount > 0 && selectedCount < checkboxes.length;
      }
    }

    if (checkAll) {
      checkAll.addEventListener('change', function () {
        checkboxes.forEach(function (c) {
          c.checked = checkAll.checked;
        });
        updateState();
      });
    }

    checkboxes.forEach(function (chk) {
      chk.addEventListener('change', updateState);
    });

    form.addEventListener('submit', function (e) {
      var selectedCount = checkboxes.filter(function (c) { return c.checked; }).length;
      if (selectedCount === 0) {
        e.preventDefault();
        return;
      }
      if (!window.confirm('Xác nhận ban hành Quyết định Tốt nghiệp cho ' + selectedCount + ' sinh viên đã chọn? Quyết định sau khi ban hành sẽ không thể xóa.')) {
        e.preventDefault();
      }
    });

    updateState();
  });
})();
