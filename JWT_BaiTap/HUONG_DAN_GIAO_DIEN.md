# JWT Bai tap - giao dien da nang cap

## Pham vi thay doi
- Bai 1 (`1_JWT_jjwt_springboot3`): bo sung giao dien dang ky/dang nhap; dashboard ho so; hien thi Access Token dang duoc luu va thoi diem het han; dang xuat xoa token o trinh duyet.
- Bai 2-3 (`2_3_JWT_Nimbus_RefreshToken`): bo sung giao dien dang ky/dang nhap; dashboard hien thi Access Token va Refresh Token; nut Refresh Token, Revoke Access/Refresh Token, Logout phien hien tai va Logout All.
- Khong thay doi cac controller/service JWT, logic ky token, refresh rotation hoac luu token trong database.

## Cach chay
1. Giai nen thu muc `JWT_BaiTap`.
2. Mo moi project trong Eclipse bang Existing Maven Projects.
3. Chon Maven > Update Project cho tung project.
4. Chay project Bai 1 tren cong 8005 va Bai 2-3 tren cong 8006.
5. Mo `http://localhost:8005/login` hoac `http://localhost:8006/login`.
6. Co the dang ky tai khoan moi ngay tren giao dien, hoac dang nhap bang tai khoan da tao.

## Luu y
- Bai 1 chi co Access Token. Nut dang xuat xoa token tren trinh duyet; backend Bai 1 khong co API revoke token/refresh token.
- Bai 2-3 moi co Refresh Token, token rotation, revoke va logout-all duoc luu trong database.
- Trang thai token tren dashboard duoc doc tu token dang luu o trinh duyet; backend moi la noi quyet dinh token co hop le hay da bi thu hoi.
- Hai project dung hai database/port theo `application.properties` cua tung project. Hay giu thong tin ket noi database phu hop voi may cua ban.
- Bootstrap va jQuery duoc tai tu CDN, nen can ket noi Internet de hien thi day du giao dien.
