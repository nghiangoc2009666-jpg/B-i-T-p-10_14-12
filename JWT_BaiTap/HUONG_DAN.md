# Bài tập JWT – Lập trình Web (WEBPR330479)

Gói gồm 2 project Maven (Spring Boot 3.3.5, Spring Security 6, Java 17):

| Thư mục | Yêu cầu | Nội dung | Port |
|---|---|---|---|
| `1_JWT_jjwt_springboot3` | **Bài 1** | Làm lại ví dụ trong bài giảng (thư viện **jjwt 0.12.6**) | 8005 |
| `2_3_JWT_Nimbus_RefreshToken` | **Bài 2 + 3** | Thay jjwt bằng **Nimbus JOSE + JWT**; thêm **refresh token / revoke token** lưu trong DB | 8006 |

---

## 1. Chuẩn bị

- JDK 17 trở lên, Eclipse IDE for Enterprise Java and Web Developers (bản 2023+ đã có sẵn Maven/m2e và JUnit 5).
- MySQL 8 (tuỳ chọn). Nếu không cài MySQL vẫn chạy được bằng H2 (xem mục 4).
- Postman (tuỳ chọn).

### Cài Lombok cho Eclipse (làm 1 lần)
Project dùng `@Data`, `@Getter`… nên Eclipse cần Lombok, nếu không sẽ báo đỏ hàng loạt lỗi `getXxx() undefined`.
1. Tìm file `lombok.jar` trong `~/.m2/repository/org/projectlombok/lombok/<version>/` (có sau lần Maven tải dependency đầu tiên), hoặc tải từ projectlombok.org.
2. Chạy `java -jar lombok.jar` → chọn thư mục Eclipse → **Install/Update** → khởi động lại Eclipse.

## 2. Import vào Eclipse
1. Giải nén file zip.
2. **File → Import → Maven → Existing Maven Projects** → chọn thư mục vừa giải nén (Eclipse tự thấy cả 2 project) → Finish.
3. Chờ Maven tải thư viện. Nếu còn báo lỗi: chuột phải project → **Maven → Update Project…** (Alt+F5) → tick *Force Update of Snapshots/Releases* → OK.

## 3. Cấu hình
Mở `src/main/resources/application.properties` và sửa `spring.datasource.username/password` cho đúng MySQL của bạn. Database sẽ tự được tạo (`createDatabaseIfNotExist=true`), bảng tự tạo (`ddl-auto=update`).

Khoá bí mật JWT: `security.jwt.secret-key` (Base64, ≥ 256 bit). Tạo khoá mới: `openssl rand -base64 32`.

## 4. Chạy ứng dụng
**Cách A – MySQL (mặc định):** mở class chính
- Bài 1: `vn.iotstar.JwtSpringboot3Application`
- Bài 2+3: `vn.iotstar.JwtNimbusApplication`

chuột phải → **Run As → Java Application** (hoặc *Spring Boot App* nếu đã cài STS).

**Cách B – H2 in-memory (không cần MySQL):** chuột phải class chính → **Run As → Run Configurations… → Java Application → tab Arguments → Program arguments** điền:
```
--spring.profiles.active=h2
```
→ Run. (Dữ liệu mất khi tắt ứng dụng.)

Thấy log `Started ... in x seconds` là chạy được. Mở trình duyệt:
- Bài 1: <http://localhost:8005/login>
- Bài 2+3: <http://localhost:8006/login>

## 5. Chạy test tự động bằng JUnit trong Eclipse
Test dùng H2 nên **không cần MySQL**, không cần chạy ứng dụng trước.
1. Chuột phải project → **Run As → JUnit Test** (hoặc mở `src/test/java/vn/iotstar/...Test.java` → chuột phải → Run As → JUnit Test).
2. Xem tab **JUnit**: tất cả test phải xanh.

| Project | Class test | Kiểm tra |
|---|---|---|
| Bài 1 | `AuthFlowTest` | đăng ký → đăng nhập → gọi `/users/me`; không token → 403; token rác → 401; sửa chữ ký → 401; sai mật khẩu → 401; không lộ hash mật khẩu |
| Bài 2+3 | `TokenLifecycleTest` | login trả access+refresh; refresh token không dùng làm access token (và ngược lại); **xoay vòng refresh token**; **phát hiện dùng lại refresh token cũ → thu hồi toàn bộ**; logout; revoke; không revoke được token người khác; logout-all |

(Hoặc chạy bằng Maven: chuột phải project → Run As → **Maven test**.)

## 6. Test thủ công bằng Postman
Import file `Postman_Bai1.postman_collection.json` (bài 1) hoặc `Postman_Nimbus_Refresh.postman_collection.json` (bài 2+3). Chạy lần lượt từ trên xuống, token được tự lưu vào biến.

### Bài 1 (port 8005)
| Bước | Request | Kết quả mong đợi |
|---|---|---|
| 1 | `POST /auth/signup` body `{"email":"trungnh@hcmute.edu.vn","password":"123456","fullName":"Nguyễn Hữu Trung"}` | 200, trả user (không có password) |
| 2 | `POST /auth/login` body `{"email":"...","password":"123456"}` | 200 `{"token":"eyJ...","expiresIn":3600000}` |
| 3 | `GET /users/me` không token | **403** |
| 4 | `GET /users/me` + *Authorization → Bearer Token* | 200, thông tin user |
| 5 | `GET /users/` + Bearer Token | 200, danh sách user |
| 6 | `GET /users/me` với token `dfdfdf` | **401** (slide gốc trả 500) |

Giao diện web: vào `/login` → đăng nhập → chuyển sang `/user/profile` hiện tên + ảnh → nút Logout xoá token.

### Bài 2+3 (port 8006)
| Bước | Request | Kết quả |
|---|---|---|
| 1 | `POST /auth/signup` | 200 |
| 2 | `POST /auth/login` | 200 `{accessToken, refreshToken, tokenType, expiresIn(15p=900s), refreshExpiresIn}` |
| 3 | `GET /users/me` + access token | 200 |
| 4 | `POST /auth/refresh` `{"refreshToken":"..."}` | 200, cặp token **mới**; access token cũ & refresh token cũ bị vô hiệu |
| 5 | Gọi lại `/auth/refresh` với refresh token **cũ** | 401 + toàn bộ token của user bị thu hồi (phát hiện bị đánh cắp) |
| 6 | `POST /auth/revoke` `{"token":"..."}` + Bearer | thu hồi 1 token của chính mình |
| 7 | `POST /auth/logout` + Bearer | thu hồi phiên hiện tại; `/users/me` sau đó → 401 |
| 8 | `POST /auth/logout-all` + Bearer | thu hồi mọi phiên (mọi thiết bị) |

Giao diện web `/login` → `/user/profile`: khi access token hết hạn (401), `mainjs.js` tự gọi `/auth/refresh` rồi thử lại.

### Xem bảng token trong MySQL
```sql
USE jwt_nimbus_refresh;
SELECT id, token_type, sid, user_id, revoked, rotated, expires_at, revoked_at FROM jwt_tokens ORDER BY id DESC;
```
Sau khi `refresh` bạn sẽ thấy refresh token cũ có `revoked=1, rotated=1`; sau `logout` các dòng của phiên có `revoked=1`.

---

## 7. Những điểm đã sửa so với code trong slide (Bài 1)
1. **Tên property không khớp**: slide ghi `security.jwt.secretkey` nhưng code đọc `${security.jwt.secret-key}` → lỗi khởi động. Đã thống nhất `secret-key`.
2. **Hard-code 30 giờ** trong `buildToken` (comment ghi 30h, file cấu hình 1h) → dùng đúng `security.jwt.expiration-time`.
3. **Lộ hash mật khẩu** trong JSON trả về (`/auth/signup`, `/users/me`) → `@JsonIgnore` trên `password`.
4. Cột `images` `nullable=false` nhưng signup không set → lỗi insert. Đã cho phép null + ảnh mặc định `/images/default.svg`.
5. Pattern `"/login**"` không hợp lệ với `PathPattern` của Spring 6 → thay bằng `"/login"`, bỏ `AntPathRequestMatcher` lẫn lộn.
6. Filter thiếu `@Qualifier("handlerExceptionResolver")` (có nhiều bean `HandlerExceptionResolver`) và `GlobalExceptionHandler` trả 403 cho token hết hạn/sai chữ ký trong khi bảng slide ghi 401; token sai định dạng trả 500 → đã gom `JwtException` về **401**.
7. `mainjs.js`: biến `e` không khai báo trong `error:`, và trang login cũng gọi `/users/me` gây alert → chỉ gọi khi ở trang profile.
8. Thêm `.cors(Customizer.withDefaults())` (bean CORS trong slide chưa được dùng), `IDENTITY` thay `AUTO`.

## 8. Bài 2 – jjwt vs Nimbus JOSE + JWT
| | jjwt | Nimbus (`com.nimbusds:nimbus-jose-jwt`) |
|---|---|---|
| Tạo token | `Jwts.builder()...signWith(key, Jwts.SIG.HS256).compact()` | `new SignedJWT(header, claimsSet)` → `jwt.sign(new MACSigner(secret))` → `jwt.serialize()` |
| Kiểm tra | `Jwts.parser().verifyWith(key).build().parseSignedClaims(t)` (tự kiểm tra chữ ký + `exp`, ném `JwtException`) | `SignedJWT.parse(t)` → `jwt.verify(new MACVerifier(secret))` → tự kiểm `exp`, `iss`… (API mức thấp hơn, kiểm tra thủ công) |
| Ngoại lệ | `ExpiredJwtException`, `SignatureException`… | `ParseException`, `JOSEException` (checked) → project bọc thành `InvalidTokenException` / `TokenExpiredException` |
| Phạm vi | JWT/JWS/JWE | JWT/JWS/JWE/JWK đầy đủ, là thư viện bên dưới của Spring Security OAuth2 Resource Server |

Trong `JwtService` (Nimbus) đã kiểm tra: đúng định dạng, thuật toán = HS256 (chặn `alg=none`/đổi thuật toán), chữ ký, `iss`, `exp`, loại token (`access`/`refresh`), có `jti` và `sid`.

## 9. Bài 3 – Quản lý token trong database
**Thiết kế:** mô hình *whitelist*. Mỗi access/refresh token phát hành ra đều được ghi 1 dòng vào bảng `jwt_tokens` (chỉ lưu `jti`, **không** lưu chuỗi token). Token hợp lệ ⇔ chữ ký đúng + chưa hết hạn + dòng tương ứng còn `revoked=false`. `JwtAuthenticationFilter` kiểm tra DB ở mỗi request (đổi lại: JWT không còn hoàn toàn stateless, nhưng thu hồi được ngay).

| Cột | Ý nghĩa |
|---|---|
| `jti` | mã duy nhất của token (claim `jti`) |
| `sid` | mã phiên đăng nhập (claim `sid`); access + refresh của cùng 1 lần login chung `sid` |
| `token_type` | `ACCESS` / `REFRESH` |
| `revoked`, `revoked_at` | đã bị thu hồi |
| `rotated` | refresh token đã được đổi lấy cặp mới (dùng để phát hiện bị dùng lại) |
| `expires_at` | hạn dùng; job `TokenCleanupJob` mỗi giờ xoá dòng hết hạn > 1 ngày |

Access token sống ngắn (15 phút), refresh token 7 ngày (đổi ở `application.properties`).

**Luồng refresh (rotation):** client gửi refresh token → server kiểm tra JWT + dòng DB → đánh dấu refresh cũ `revoked+rotated`, thu hồi access cũ của phiên → phát cặp mới cùng `sid`. Nếu một refresh token đã `rotated` bị gửi lại ⇒ coi là bị đánh cắp ⇒ thu hồi **toàn bộ** token của user (`@Transactional(noRollbackFor=...)` để việc thu hồi vẫn được commit khi trả 401).

## 10. Lỗi thường gặp
| Hiện tượng | Cách xử lý |
|---|---|
| Eclipse báo đỏ `getFullName()`, `setToken()`… | Chưa cài Lombok (mục 1) rồi Maven → Update Project |
| `Access denied for user 'root'` / `Communications link failure` | Sai user/mật khẩu MySQL hoặc MySQL chưa chạy → sửa `application.properties` hoặc chạy bằng profile `h2` |
| `Port 8005 was already in use` | Tắt ứng dụng đang chạy (nút đỏ ở tab Console) hoặc đổi `server.port` |
| `Unsupported class file major version` | Eclipse đang dùng JRE thấp hơn 17: Project → Properties → Java Build Path → Libraries → JRE System Library 17 |
| `The signing key's size is ... bits` / `secret-key phai >= 256 bit` | Khoá quá ngắn → `openssl rand -base64 32` |
| JUnit không tìm thấy test | Đảm bảo `src/test/java` là Source Folder (Maven → Update Project) |

> Lưu ý bảo mật (đúng như slide): bài mẫu lưu token ở `localStorage` nên dễ bị XSS; production nên dùng cookie `HttpOnly + Secure`, HTTPS và secret lấy từ biến môi trường, không commit vào git.
