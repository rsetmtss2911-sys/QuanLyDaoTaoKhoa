# Hướng dẫn cấu hình & chuyển đổi TLS SQL Server (Trường hợp A → Trường hợp B)

Tài liệu này lưu lại lộ trình cấu hình kết nối TLS bảo mật giữa ứng dụng Spring Boot (`qldtkhoa-app`) và Microsoft SQL Server khi chuyển từ giai đoạn phát triển cục bộ (**Trường hợp A**) sang giai đoạn hoàn thiện / triển khai chuẩn bảo mật (**Trường hợp B**).

---

## 1. Bối cảnh và khả năng chuyển đổi A → B

- **Trong giai đoạn phát triển local (Trường hợp A):**
  - [src/main/resources/application.properties](../src/main/resources/application.properties) cấu hình mặc định:
    ```properties
    spring.datasource.url=jdbc:sqlserver://${db.host:localhost}:${db.port:1433};databaseName=${db.name:App_QLDTKhoa};encrypt=true;trustServerCertificate=${db.trust-server-certificate:false};loginTimeout=15;lockTimeout=3000;socketTimeout=${db.socket-timeout:30000}
    ```
  - Ở máy cá nhân, bạn có thể tạm bật `spring.profiles.active=dev` (hoặc `db.trust-server-certificate=true`) trong `config/application-local.properties` để bỏ qua lỗi `PKIX path building failed` do SQL Server local dùng chứng chỉ tự ký chưa được Java tin cậy.
- **Chuyển từ A sang B có được không?**
  - **Hoàn toàn được.** Việc chuyển đổi chỉ diễn ra ở tầng cấu hình kết nối và hạ tầng chứng chỉ, **không cần sửa code Java, entity, service hay schema SQL Server**.

### Checklist lưu ý trước khi chuyển từ A → B
1. **Tắt profile `dev` / `local`:** Xóa hoặc comment `spring.profiles.active=dev` và `db.trust-server-certificate=true` để `db.trust-server-certificate` quay về giá trị mặc định `false`.
2. **Tắt khung tài khoản demo:** Đảm bảo `app.ui.show-demo-credentials=false` (không bật `true` trên môi trường thật).
3. **Kiểm tra dữ liệu tài khoản mẫu:** Nếu trước đó bạn dùng profile `dev` khiến `DataInitializer` nạp các tài khoản kiểm thử vào database và bạn dùng lại chính database đó, hãy xóa hoặc đổi mật khẩu các tài khoản mẫu trước khi bàn giao/triển khai.

---

## 2. Các bước triển khai Trường hợp B (`trustServerCertificate=false`)

Với `encrypt=true;trustServerCertificate=false`, `mssql-jdbc` kiểm tra **2 điều kiện**:
1. Chứng chỉ của SQL Server phải thuộc chuỗi tin cậy trong Java TrustStore (**PKIX**).
2. Tên máy chủ kết nối (`db.host`) phải khớp với **SAN (Subject Alternative Name)** hoặc **CN** của chứng chỉ.

### Bước 1: Kiểm tra chứng chỉ hiện tại của SQL Server
1. Mở **SQL Server Configuration Manager** → *SQL Server Network Configuration* → *Protocols for `<InstanceName>`* → *Properties* → tab **Certificate**.
2. Kiểm tra xem mục **Certificate** đã được chọn chứng chỉ cố định chưa:
   - Nếu đang để trống, SQL Server sẽ tự sinh chứng chỉ tạm (`SSL_Self_Signed_Fallback`) mỗi lần service khởi động lại. **Không thể** dùng chứng chỉ tạm này cho Trường hợp B vì public key sẽ thay đổi sau mỗi lần restart.

---

### Bước 2: Chuẩn bị & gắn chứng chỉ TLS cố định cho SQL Server

#### Nhánh 2.1: Máy local hoặc mạng nội bộ chưa có CA
1. Mở **PowerShell (Run as Administrator)** và tạo chứng chỉ tự ký cố định trong kho `LocalMachine\My` với SAN khớp `localhost` (và tên máy / `127.0.0.1` nếu cần):
   ```powershell
   $cert = New-SelfSignedCertificate `
     -DnsName "localhost", $env:COMPUTERNAME, "127.0.0.1" `
     -CertStoreLocation "cert:\LocalMachine\My" `
     -FriendlyName "SQL Server Local TLS" `
     -KeySpec KeyExchange `
     -KeyExportPolicy Exportable `
     -NotAfter (Get-Date).AddYears(3) `
     -TextExtension @("2.5.29.37={text}1.3.6.1.5.5.7.3.1")
   $cert.Thumbprint
   ```
2. Cấp quyền đọc Private Key cho tài khoản chạy dịch vụ SQL Server:
   - Mở `certlm.msc` (*Manage computer certificates*) → *Personal* → *Certificates* → chuột phải vào chứng chỉ `SQL Server Local TLS` → *All Tasks* → *Manage Private Keys...* → thêm quyền **Read** cho tài khoản dịch vụ SQL Server (ví dụ `NT SERVICE\MSSQLSERVER`).
3. Gắn chứng chỉ vào SQL Server:
   - Mở **SQL Server Configuration Manager** → *Protocols* → *Properties* → tab **Certificate** → chọn `SQL Server Local TLS` → **Apply / OK**.
   - Khởi động lại dịch vụ **SQL Server**.
4. Xuất phần **public certificate** (chỉ `.cer`, **không** xuất private key):
   ```powershell
   Export-Certificate -Cert "cert:\LocalMachine\My\$($cert.Thumbprint)" -FilePath ".\sqlserver-local.cer"
   ```

#### Nhánh 2.2: Môi trường Staging / Production có Domain & CA
- Dùng chứng chỉ TLS hợp lệ do CA công cộng hoặc Enterprise CA nội bộ cấp (SAN khớp đúng FQDN của `db.host`) và gắn vào SQL Server như trên.
- Nếu dùng CA công cộng đã nằm sẵn trong JDK `cacerts`, bạn có thể bỏ qua Bước 3.
- Nếu dùng Enterprise CA nội bộ, lấy file **Root/Intermediate CA `.cer`** để import ở Bước 3.

---

### Bước 3: Đưa chứng chỉ vào Java TrustStore

JDK hiện tại của dự án là Temurin 25 (`%JAVA_HOME%`, ví dụ `E:\Java_Ecipse_JDK\`). Có 2 lựa chọn:

#### Cách 3a: Tạo TrustStore riêng cho kết nối SQL Server (Khuyến nghị)
- Import file `.cer` vào một file TrustStore `PKCS12` đặt ở ngoài mã nguồn (ví dụ `%USERPROFILE%\.certs\sqlserver-truststore.p12`) hoặc trong `config/` (nếu đặt trong `config/`, phải ignore khỏi Git và build JAR):
  ```powershell
  keytool -importcert -noprompt `
    -alias qldt-sqlserver `
    -file .\sqlserver-local.cer `
    -keystore .\config\sqlserver-truststore.p12 `
    -storetype PKCS12
  ```
- Nếu lưu trong `config/`, cần kiểm tra:
  - Thêm `*.p12`, `*.jks`, `*.cer` vào `.gitignore` để không bao giờ commit lên Git.
  - Loại trừ chúng trong `<resources>` của `pom.xml` (tương tự `application-local.properties`) để không đóng gói vào file `.jar`.

#### Cách 3b: Import trực tiếp vào `cacerts` mặc định của JDK
- Chạy PowerShell (Run as Administrator):
  ```powershell
  keytool -importcert -noprompt `
    -alias qldt-sqlserver `
    -file .\sqlserver-local.cer `
    -keystore "$env:JAVA_HOME\lib\security\cacerts" `
    -storetype JKS
  ```
  *(Mật khẩu mặc định của `cacerts` thường là `changeit` nếu chưa đổi.)*
- Lưu ý: Khi cài đặt lại hoặc nâng cấp phiên bản JDK mới, cần import lại chứng chỉ này.

---

### Bước 4: Cấu hình ứng dụng cho Trường hợp B

1. Trong `config/application-local.properties` (hoặc biến môi trường trên server):
   - Đảm bảo **không** bật `spring.profiles.active=dev` và **không** đặt `db.trust-server-certificate=true` (hoặc đặt tường minh `db.trust-server-certificate=false`).
   - Đặt `app.ui.show-demo-credentials=false`.
2. Nếu dùng **Cách 3a** (TrustStore riêng):
   - Khai báo thêm tham số `trustStore` và `trustStorePassword` cho JDBC URL qua placeholder trong `src/main/resources/application.properties` (tuyệt đối không hardcode mật khẩu trong `application.properties`, truyền qua biến môi trường hoặc `application-local.properties`), hoặc truyền trực tiếp qua thuộc tính kết nối JDBC khi triển khai.
   - *Lưu ý:* Ưu tiên cấu hình `trustStore` trong JDBC URL của SQL Server thay vì `-Djavax.net.ssl.trustStore` toàn JVM, để không làm mất danh sách CA mặc định (`cacerts`) cho các kết nối HTTPS khác của ứng dụng.
3. Nếu dùng **Cách 3b** (`cacerts`) hoặc CA công cộng:
   - Không cần chỉnh sửa gì thêm trong `src/main/resources/application.properties`.

---

### Bước 5: Kiểm tra & xác nhận sau chuyển đổi

1. Chạy ứng dụng:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
2. Kiểm tra log khởi động:
   - Dòng `Database JDBC URL` hiển thị `trustServerCertificate=false` và `encrypt=True`.
   - `QldtKhoaHikariPool` khởi tạo kết nối thành công tới `App_QLDTKhoa/dbo`.
   - Hibernate hoàn tất `ddl-auto=validate`, Tomcat khởi động thành công và **không** xuất hiện `WARN` / `ERROR` nào.
3. Chạy bộ test để xác nhận toàn bộ kiểm thử vẫn đạt:
   ```powershell
   .\mvnw.cmd test
   ```
