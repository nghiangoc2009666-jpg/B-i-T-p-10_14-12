$(function () {
    const $notice = $('#notice');
    function message(text, type) {
        $notice.removeClass('d-none alert-success alert-danger alert-info')
            .addClass('alert-' + (type || 'info')).text(text);
    }
    function hideMessage() { $notice.addClass('d-none').text(''); }
    function showLogin() {
        $('#loginForm').removeClass('d-none'); $('#registerForm').addClass('d-none');
        $('#subtitle').text('Đăng nhập vào tài khoản của bạn'); hideMessage();
    }
    function showRegister() {
        $('#registerForm').removeClass('d-none'); $('#loginForm').addClass('d-none');
        $('#subtitle').text('Tạo tài khoản mới'); hideMessage();
    }
    $('#projectLabel').text('JJWT');
    $('#showRegister').on('click', showRegister);
    $('#showLogin').on('click', showLogin);

    $('#loginForm').on('submit', function (e) {
        e.preventDefault(); hideMessage();
        const $button = $('#loginButton').prop('disabled', true).text('Đang đăng nhập...');
        $.ajax({
            type: 'POST', url: '/auth/login', contentType: 'application/json',
            data: JSON.stringify({email: $('#email').val().trim(), password: $('#password').val()}),
            success: function (data) {
                localStorage.setItem('token', data.token);
                window.location.href = '/user/profile';
            },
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
                showLogin(); $('#email').val($('#regEmail').val().trim()); $('#password').val('');
                message('Đăng ký thành công. Hãy đăng nhập bằng tài khoản vừa tạo.', 'success');
            },
            error: function (xhr) { message(xhr.responseJSON?.message || 'Đăng ký thất bại. Email có thể đã tồn tại.', 'danger'); },
            complete: function () { $button.prop('disabled', false).text('Tạo tài khoản'); }
        });
    });

    function logout() { localStorage.removeItem('token'); window.location.href = '/login'; }
    $('#logout, #logoutSecondary').on('click', logout);
    function shortToken(token) { return token ? token.slice(0, 24) + ' … ' + token.slice(-16) : 'Không tìm thấy token'; }
    function expiry(token) {
        try {
            const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
            return payload.exp ? new Date(payload.exp * 1000).toLocaleString('vi-VN') : 'Không xác định';
        } catch (_) { return 'Không xác định'; }
    }
    function loadProfile() {
        if (!localStorage.getItem('token')) { window.location.href = '/login'; return; }
        $.ajax({
            type: 'GET', url: '/users/me', dataType: 'json',
            beforeSend: function (xhr) { xhr.setRequestHeader('Authorization', 'Bearer ' + localStorage.getItem('token')); },
            success: function (data) {
                $('#profile').text(data.fullName || 'Người dùng');
                $('#userEmail').text(data.email || '');
                if (data.images) $('#images').attr('src', data.images);
                $('#tokenPreview').text(shortToken(localStorage.getItem('token')));
                $('#tokenExpiry').text(expiry(localStorage.getItem('token')));
                hideMessage();
            },
            error: function () { message('Token không hợp lệ hoặc đã hết hạn. Vui lòng đăng nhập lại.', 'danger'); setTimeout(logout, 1200); }
        });
    }
    if ($('#profile').length) loadProfile();
    $('#reloadProfile').on('click', loadProfile);
});
