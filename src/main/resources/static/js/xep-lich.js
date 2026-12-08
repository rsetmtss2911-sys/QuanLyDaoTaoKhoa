/**
 * QLDT Khoa - Tương tác lưới Xếp lịch giảng dạy (CSP-safe)
 */
(function () {
  'use strict';

  function formatThu(thuVal) {
    if (!thuVal) return '';
    return thuVal === '8' ? 'Chủ nhật' : 'Thứ ' + thuVal;
  }

  function showConflictAlert(cell) {
    var alertEl = document.getElementById('scheduleConflictAlert');
    var msgEl = document.getElementById('scheduleConflictMessage');
    if (!alertEl || !msgEl) return;

    var board = document.getElementById('xepLichBoard');
    var viewMode = board ? (board.getAttribute('data-view-mode') || 'THEO_PHONG') : 'THEO_PHONG';

    var thuLabel = formatThu(cell.getAttribute('data-thu'));
    var lhp = cell.getAttribute('data-slot-lhp') || '';
    var mon = cell.getAttribute('data-slot-mon') || '';
    var room = cell.getAttribute('data-slot-room') || (board ? (board.getAttribute('data-current-room') || '') : '');
    var gv = cell.getAttribute('data-slot-gv') || '';
    var range = cell.getAttribute('data-slot-range') || cell.getAttribute('data-tiet') || '';

    var courseDesc = lhp + (mon ? ' - ' + mon : '');
    var message;
    if (viewMode === 'THEO_PHONG') {
      message = 'Không thể xếp lịch (Trùng phòng học): Phòng ' + room +
        ' đã có lớp ' + courseDesc + (gv ? ' (GV: ' + gv + ')' : '') +
        ' vào ' + thuLabel + ', tiết ' + range + '.';
    } else if (viewMode === 'THEO_GIANG_VIEN') {
      message = 'Không thể xếp lịch (Trùng lịch giảng viên): Giảng viên ' + (gv || 'phụ trách') +
        ' đang dạy lớp ' + courseDesc + (room ? ' tại phòng ' + room : '') +
        ' vào ' + thuLabel + ', tiết ' + range + '.';
    } else {
      message = 'Không thể xếp lịch (Trùng lịch): Khung giờ ' + thuLabel +
        ', tiết ' + range + ' đã có lớp ' + courseDesc + '.';
    }

    msgEl.textContent = message;
    alertEl.classList.remove('d-none');
    alertEl.classList.add('d-flex');
    if (typeof alertEl.scrollIntoView === 'function') {
      alertEl.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
  }

  function hideConflictAlert() {
    var alertEl = document.getElementById('scheduleConflictAlert');
    if (!alertEl) return;
    alertEl.classList.add('d-none');
    alertEl.classList.remove('d-flex');
  }

  function openAddScheduleModal(cellEl) {
    var thuVal = cellEl.getAttribute('data-thu');
    var tietVal = cellEl.getAttribute('data-tiet');
    if (thuVal) {
      var thuSelect = document.getElementById('modalThu');
      if (thuSelect) thuSelect.value = thuVal;
    }
    if (tietVal) {
      var startInput = document.getElementById('modalTietBatDau');
      var endInput = document.getElementById('modalTietKetThuc');
      if (startInput) startInput.value = tietVal;
      if (endInput) {
        var end = parseInt(tietVal, 10) + 2;
        if (end > 15) end = 15;
        endInput.value = end;
      }
    }
    var modalEl = document.getElementById('addScheduleModal');
    if (modalEl && window.bootstrap) {
      bootstrap.Modal.getOrCreateInstance(modalEl).show();
    }
  }

  document.addEventListener('DOMContentLoaded', function () {
    var closeBtn = document.getElementById('scheduleConflictClose');
    if (closeBtn) {
      closeBtn.addEventListener('click', hideConflictAlert);
    }

    document.querySelectorAll('.timetable-cell-interactive').forEach(function (cell) {
      cell.addEventListener('click', function (e) {
        if (e.target.closest('form') || e.target.closest('button')) {
          return;
        }
        var isOccupied = cell.getAttribute('data-occupied') === 'true'
          || cell.querySelector('.timetable-slot, .timetable-slot-continuation') !== null;
        if (isOccupied) {
          showConflictAlert(cell);
          return;
        }
        hideConflictAlert();
        openAddScheduleModal(cell);
      });
    });
  });
})();
