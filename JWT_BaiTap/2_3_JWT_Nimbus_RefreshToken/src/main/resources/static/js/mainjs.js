$(function () {
    const $notice = $('#notice');
    function message(text, type) {
        $notice.removeClass('d-none alert-success alert-danger alert-info')
            .addClass('alert-' + (type || 'info')).text(text);
    }
    function hideMessage() { $notice.addClass('d-none').text(''); }
    function saveTokens(data) {
        localStorage.setItem('accessToken', data.accessToken);
        localStorage.setItem('refreshToken', data.refreshToken);
        renderTokens();
    }
    function clearTokens() {
        localStorage.removeItem('accessToken');
        localStorage.removeItem('refreshToken');
    }
    function goLogin() { clearTokens(); window.location.href = '/login'; }
    function shortToken(token) { return token ? token.slice(0, 25) + ' … ' + token.slice(-17) : 'Chưa có token'; }
    function tokenExpiry(token) {
        try {
            const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
            if (!payload.exp) return 'Không xác định thời hạn';
            const date = new Date(payload.exp * 1000);
            const remaining = Math.max(0, payload.exp * 1000 - Date.now());
            const mins = Math.floor(remaining / 60000);
            return 'Hết hạn: ' + date.toLocaleString('vi-VN') + (remaining > 0 ? ' · Còn khoảng ' + mins + ' phút' : ' · Đã hết hạn');
        } catch (_) { return 'Không đọc được thời hạn token'; }
    }
    function renderTokens() {
        const access = localStorage.getItem('accessToken');
        const refresh = localStorage.getItem('refreshToken');
        $('#accessPreview').text(shortToken(access));
        $('#refreshPreview').text(shortToken(refresh));
        $('#accessExpiry').text(access ? tokenExpiry(access) : '');
        $('#refreshExpiry').text(refresh ? tokenExpiry(refresh) : '');
        $('#accessStatus').text(access ? 'Đã lưu' : 'Không có').toggleClass('text-bg-success', !!access).toggleClass('text-bg-secondary', !access);
        $('#refreshStatus').text(refresh ? 'Đã lưu' : 'Không có').toggleClass('text-bg-success', !!refresh).toggleClass('text-bg-secondary', !refresh);
    }
    function authHeader(xhr) {
        const token = localStorage.getItem('accessToken');
        if (token) xhr.setRequestHeader('Authorization', 'Bearer ' + token);
    }
    function refreshTokens() {
        const refresh = localStorage.getItem('refreshToken');
        if (!refresh) return $.Deferred().reject({responseJSON:{message:'Không tìm thấy Refresh Token'}}).promise();
        return $.ajax({
            type: 'POST', url: '/auth/refresh', contentType: 'application/json', dataType: 'json',
            data: JSON.stringify({refreshToken: refresh})
        }).done(saveTokens);
    }
    function loadProfile(retried) {
        if (!localStorage.getItem('accessToken')) { goLogin(); return; }
        $.ajax({
            type: 'GET', url: '/users/me', dataType: 'json', beforeSend: authHeader,
            success: function (data) {
                $('#profile').text(data.fullName || 'Người dùng');
                $('#userEmail').text(data.email || '');
                if (data.images) $('#images').attr('src', data.images);
                $('#connectionStatus').text('● Đã xác thực').removeClass('text-bg-secondary').addClass('text-bg-success');
                renderTokens(); hideMessage();
            },
            error: function (xhr) {
                if (xhr.status === 401 && !retried && localStorage.getItem('refreshToken')) {
                    refreshTokens().done(function () { loadProfile(true); }).fail(function (err) {
                        message(err.responseJSON?.message || 'Refresh Token không hợp lệ hoặc đã bị thu hồi. Hãy đăng nhập lại.', 'danger');
                        setTimeout(goLogin, 1500);
                    });
                } else {
                    message('Không thể xác thực. Vui lòng đăng nhập lại.', 'danger');
                    setTimeout(goLogin, 1200);
                }
            }
        });
    }
    function confirmAction(text, action) {
        $('#confirmText').text(text);
        const modalElement = document.getElementById('confirmModal');
        if (!modalElement || !window.bootstrap) {
            if (window.confirm(text)) action();
            return;
        }
        const modal = bootstrap.Modal.getOrCreateInstance(modalElement);
        $('#confirmAction').off('click').on('click', function () { modal.hide(); action(); });
        modal.show();
    }

    // Login + registration screen
    $('#showRegister').on('click', function () {
        $('#loginForm').addClass('d-none'); $('#registerForm').removeClass('d-none');
        $('#subtitle').text('Tạo tài khoản mới'); hideMessage();
    });
    $('#showLogin').on('click', function () {
        $('#registerForm').addClass('d-none'); $('#loginForm').removeClass('d-none');
        $('#subtitle').text('Đăng nhập vào tài khoản của bạn'); hideMessage();
    });
    $('#loginForm').on('submit', function (e) {
        e.preventDefault(); hideMessage();
        const $button = $('#loginButton').prop('disabled', true).text('Đang đăng nhập...');
        $.ajax({
            type: 'POST', url: '/auth/login', contentType: 'application/json', dataType: 'json',
            data: JSON.stringify({email: $('#email').val().trim(), password: $('#password').val()}),
            success: function (data) { saveTokens(data); window.location.href = '/user/profile'; },
            error: function (xhr) { message(xhr.responseJSON?.message || 'Đăng nhập thất bại. Kiểm tra email và mật khẩu.', 'danger'); },
            complete: function () { $button.prop('disabled', false).text('Đăng nhập'); }
        });
    });
    $('#registerForm').on('submit', function (e) {
        e.preventDefault(); hideMessage();
        const $button = $('#registerButton').prop('disabled', true).text('Đang tạo tài khoản...');
        $.ajax({
            type: 'POST', url: '/auth/signup', contentType: 'application/json',
            data: JSON.stringify({fullName: $('#fullName').val().trim(), email: $('#regEmail').val().trim(),
                password: $('#regPassword').val(), images: '/images/default.svg'}),
            success: function () {
                $('#showLogin').trigger('click'); $('#email').val($('#regEmail').val().trim()); $('#password').val('');
                message('Đăng ký thành công. Hãy đăng nhập bằng tài khoản vừa tạo.', 'success');
            },
            error: function (xhr) { message(xhr.responseJSON?.message || 'Đăng ký thất bại. Email có thể đã tồn tại.', 'danger'); },
            complete: function () { $button.prop('disabled', false).text('Tạo tài khoản'); }
        });
    });

    // Dashboard actions
    if ($('#profile').length) { renderTokens(); loadProfile(false); }
    $('#reloadProfile').on('click', function () { loadProfile(false); });
    $('#refreshButton').on('click', function () {
        const $button = $(this).prop('disabled', true).text('Đang refresh...');
        refreshTokens().done(function () { message('Refresh thành công. Cặp token mới đã được lưu; token cũ của phiên đã bị xoay vòng.', 'success'); loadProfile(false); })
            .fail(function (xhr) { message(xhr.responseJSON?.message || 'Refresh thất bại. Token có thể đã hết hạn hoặc bị thu hồi.', 'danger'); renderTokens(); })
            .always(function () { $button.prop('disabled', false).text('↻ Refresh Token ngay'); });
    });
    $('#logout').on('click', function () {
        confirmAction('Bạn muốn đăng xuất phiên hiện tại? Access Token và Refresh Token của phiên này sẽ bị thu hồi.', function () {
            $.ajax({type:'POST', url:'/auth/logout', beforeSend:authHeader})
                .done(function () { message('Đã thu hồi phiên đăng nhập.', 'success'); })
                .always(function () { goLogin(); });
        });
    });
    $('#logoutAll').on('click', function () {
        confirmAction('Đăng xuất tất cả thiết bị? Mọi phiên và token đang hoạt động của tài khoản sẽ bị thu hồi.', function () {
            $.ajax({type:'POST', url:'/auth/logout-all', beforeSend:authHeader})
                .done(function () { message('Đã thu hồi tất cả phiên đăng nhập.', 'success'); })
                .fail(function (xhr) { message(xhr.responseJSON?.message || 'Không thể đăng xuất tất cả thiết bị.', 'danger'); })
                .always(function () { goLogin(); });
        });
    });
    $('#revokeButton').on('click', function () {
        const type = $('#revokeType').val();
        const token = type === 'refresh' ? localStorage.getItem('refreshToken') : localStorage.getItem('accessToken');
        if (!token) { message('Không tìm thấy token để thu hồi.', 'danger'); return; }
        confirmAction('Bạn chắc chắn muốn thu hồi ' + (type === 'refresh' ? 'Refresh Token (toàn bộ phiên tương ứng)' : 'Access Token') + '?', function () {
            $.ajax({
                type:'POST', url:'/auth/revoke', contentType:'application/json', beforeSend:authHeader,
                data:JSON.stringify({token:token})
            }).done(function () {
                if (type === 'refresh') { clearTokens(); message('Refresh Token và phiên tương ứng đã bị thu hồi.', 'success'); setTimeout(goLogin, 1200); }
                else { localStorage.removeItem('accessToken'); renderTokens(); message('Access Token đã bị thu hồi. Bạn có thể dùng Refresh Token để cấp cặp token mới.', 'success'); }
            }).fail(function (xhr) { message(xhr.responseJSON?.message || 'Thu hồi token thất bại.', 'danger'); });
        });
    });
});
