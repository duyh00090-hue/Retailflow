# RETAILFLOW

  Hệ thống quản lý bán lẻ (sản phẩm, nhập kho, hóa đơn, thuế, nhật ký) có tích hợp **thanh toán chuyển khoản tự động qua mã VietQR và Casso**.
  > Smart Retail Management & Payment Automation Platform

## GIỚI THIỆU

 - Đề bài: kết nối ứng dụng với dịch vụ thanh toán online (Casso, SePay...) sao cho ứng dụng **tạo được yêu cầu thanh toán** và **được báo về khi thanh toán thành công**. Dự án chọn **Casso** để triển khai, trên nền ứng dụng quản lý bán lẻ viết bằng Java Spring Boot.
 - Tính năng đã có sẵn của ứng dụng quản lý bán lẻ:
   - Quản lý sản phẩm, danh mục; nhập/xuất Excel (Apache POI).
   - Lập phiếu nhập kho (tự cộng tồn kho), lập hóa đơn (kiểm tra tồn kho, tự trừ kho), hủy hóa đơn (hoàn hàng về kho), in hóa đơn.
   - Dashboard: doanh thu, thuế tạm tính (1,5% doanh thu), doanh thu theo tháng, top 5 sản phẩm bán chạy, cảnh báo sắp hết hàng.
   - Nhật ký thao tác (lọc theo người dùng, hành động, ngày), phân quyền ADMIN / STAFF.
 - Tính năng thanh toán được bổ sung:
   1. Mỗi hóa đơn hiển thị **mã VietQR** có sẵn số tiền và nội dung chuyển khoản `HD<id>`.
   2. Khi khách chuyển tiền, Casso gọi **webhook** `POST /api/casso/webhook` về ứng dụng; ứng dụng xác thực chữ ký, đối chiếu nội dung với hóa đơn và cập nhật trạng thái *Đã thanh toán*.
   3. Trang hóa đơn **tự cập nhật** (hỏi trạng thái mỗi 3 giây), không cần tải lại.
   4. Xử lý chuyển thiếu (cộng dồn), webhook gửi lặp (chống trùng), nội dung không khớp (lưu để đối soát), hóa đơn đã hủy; hóa đơn đã nhận tiền không thể hủy.
   5. Công cụ `tools/simulate_casso_webhook.py` giả lập Casso để test mà không cần chuyển tiền thật.
 - Ảnh chụp minh họa:\
   ![Hóa đơn có mã QR chờ thanh toán](docs/images/01-invoice-qr.png)
   ![Hóa đơn sau khi thanh toán](docs/images/02-invoice-paid.png)

## TÁC GIẢ

- Tên nhóm:......
- Thành viên trong nhóm
  |STT|Họ tên|MSSV|
  |--:|--|--|
  |1|......|......|

## MÔI TRƯỜNG HOẠT ĐỘNG

- Các thành phần:
  - **Máy trạm** (nhân viên) và **điện thoại khách hàng**: dùng trình duyệt web và ứng dụng ngân hàng.
  - **Máy chủ ứng dụng**: chạy Spring Boot (cổng 8080) gồm back-end và giao diện Thymeleaf.
  - **Máy chủ cơ sở dữ liệu**: MySQL 8 (CSDL `retail_tax`).
  - **Dịch vụ bên ngoài**: Casso (theo dõi giao dịch ngân hàng, gửi webhook), VietQR (sinh ảnh mã QR), ngân hàng.
  - **Đường hầm HTTPS** (ngrok / Cloudflare Tunnel): chỉ cần khi chạy ở máy cá nhân để Casso gọi được vào webhook.
- Nền tảng: Windows / Linux / macOS; JDK 17 trở lên; Maven (có sẵn Maven Wrapper); Python 3 (chỉ để chạy công cụ giả lập).
- Công nghệ: Spring Boot (Web MVC, Security, Data JPA/Hibernate), Thymeleaf + HTML/CSS/JavaScript, MySQL, Apache POI.

```mermaid
flowchart TB
    subgraph CLIENT["Người dùng"]
        STAFF["Nhân viên - Web Browser"]
        CUSTOMER["Khách hàng - App ngân hàng"]
    end

    subgraph APP["Máy chủ ứng dụng - Spring Boot :8080"]
        WEB["Thymeleaf + Web MVC"]
        SECURITY["Spring Security"]
        SERVICE["Service Layer"]
        PAYMENT["Payment: CassoVerifier + PaymentService"]
        WEB --> SECURITY --> SERVICE
        SERVICE --> PAYMENT
    end

    DB[("MySQL retail_tax")]

    subgraph EXTERNAL["Dịch vụ bên ngoài"]
        VIETQR["VietQR (ảnh QR)"]
        BANK["Ngân hàng"]
        CASSO["Casso"]
    end

    TUNNEL["ngrok / Cloudflare Tunnel<br/>(khi chạy local)"]

    STAFF <--> WEB
    SERVICE <--> DB
    STAFF -->|"tải ảnh QR"| VIETQR
    CUSTOMER -->|"quét QR, chuyển khoản"| BANK
    BANK --> CASSO
    CASSO -->|"webhook HTTPS"| TUNNEL --> PAYMENT
```

## HƯỚNG DẪN CÀI ĐẶT VÀ CHẠY THỬ

### 1. Chuẩn bị

 - Cài JDK 17+, MySQL 8, (tùy chọn) Python 3.
 - Tạo cơ sở dữ liệu:
   ``` sql
   CREATE DATABASE retail_tax CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
 - Kiểm tra `spring.datasource.*` trong `src/main/resources/application.properties` (địa chỉ, username, password MySQL). Các bảng được Hibernate tự tạo khi chạy (`ddl-auto=update`).

### 2. Cấu hình thanh toán bằng biến môi trường

 | Biến | Ý nghĩa | Ví dụ |
 |--|--|--|
 | `BANK_ID` | Tên ngắn ngân hàng trên VietQR hoặc mã BIN | `MBBank`, `VCB`, `970422` |
 | `BANK_ACCOUNT_NO` | Số tài khoản nhận tiền (trùng tài khoản liên kết Casso) | `0123456789` |
 | `BANK_ACCOUNT_NAME` | Tên chủ tài khoản | `NGUYEN VAN A` |
 | `CASSO_SECURE_KEY` | "Key bảo mật" của tích hợp Webhook V2 | do Casso cấp |
 | `CASSO_SECURE_TOKEN` | "Key bảo mật" của Webhook (cũ), nếu dùng | do Casso cấp |

 ``` powershell
 # Windows PowerShell
 $env:BANK_ID="MBBank"
 $env:BANK_ACCOUNT_NO="YOUR_ACCOUNT_NUMBER"
 $env:BANK_ACCOUNT_NAME="YOUR_ACCOUNT_NAME"
 $env:CASSO_SECURE_KEY="YOUR_SECRET_KEY"
 ```
 ``` bash
 # Linux / macOS
 export BANK_ID="MBBank"
 export BANK_ACCOUNT_NO="YOUR_ACCOUNT_NUMBER"
 export BANK_ACCOUNT_NAME="YOUR_ACCOUNT_NAME"
 export CASSO_SECURE_KEY="YOUR_SECRET_KEY"
 ```

 > ⚠️ Spring Boot ưu tiên **biến môi trường** hơn `application.properties`. Đã đặt biến thì sửa giá trị trong file sẽ không có tác dụng. Mọi thay đổi cấu hình chỉ có hiệu lực sau khi **chạy lại** ứng dụng. Không đưa khóa bí mật, số tài khoản thật vào mã nguồn đẩy lên GitHub.

### 3. Chạy ứng dụng

 - Dòng lệnh: `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`).
 - Eclipse:
   1. **File → Import → Maven → Existing Maven Projects**, chọn thư mục chứa `pom.xml`, tích chọn project, **Finish**; sau đó chuột phải project → **Maven → Update Project** (tích *Force Update*).
   2. Chuột phải `RetailTaxManagementApplication.java` → **Run As → Java Application**.
   3. Khai biến môi trường ở **Run → Run Configurations → Java Application → Environment**, rồi chạy lại.
   4. Nên đặt dự án ở đường dẫn ngắn, không dấu, không khoảng trắng (ví dụ `F:\retailflow`).
 - Khi Console hiện `Started RetailTaxManagementApplication`, mở http://localhost:8080.

### 4. Tạo tài khoản đăng nhập

 Dự án không có sẵn dữ liệu người dùng. Sau lần chạy đầu (đã có bảng `users`), thêm tài khoản kiểm thử:
 ``` sql
 USE retail_tax;
 INSERT INTO users (username, password, role) VALUES ('admin', '123456', 'ADMIN'), ('staff', '123456', 'STAFF');
 ```
 > Chỉ dùng để thử cục bộ; mật khẩu hiện lưu dạng thô theo mã nguồn gốc (xem mục PHÁT SINH).

### 5. Self Test: thanh toán QR không cần chuyển tiền thật

 1. Đăng nhập `admin / 123456`, tạo danh mục, sản phẩm, rồi **lập một hóa đơn** (ví dụ mã `HD12`).
 2. Bấm **Xem** hóa đơn: phải thấy mã VietQR, số tiền và nội dung chuyển khoản `HD12`. Giữ nguyên trang này.
 3. Mở terminal khác, giả lập khách chuyển đủ tiền (khóa phải trùng khóa của ứng dụng):
    ``` bash
    export CASSO_SECURE_KEY="YOUR_SECRET_KEY"   # Windows PowerShell: $env:CASSO_SECURE_KEY="YOUR_SECRET_KEY"
    python tools/simulate_casso_webhook.py --invoice 12 --amount 50000
    ```
 4. Kết quả đúng: terminal in `200 {"success":true,...}`; trong ≤ 3 giây trang hóa đơn tự đổi thành **✔ Đã thanh toán**; trang `/audit` có dòng `CASSO – THANH TOÁN`.

 Các tình huống kiểm thử thêm:

 | Tình huống | Cách thử | Kết quả mong đợi |
 |--|--|--|
 | Chuyển thiếu | `--invoice 12 --amount <nhỏ hơn tổng>` | *Thanh toán thiếu*; QR chỉ còn phần thiếu |
 | Chuyển bổ sung | Gửi thêm phần còn thiếu | Cộng dồn, chuyển *Đã thanh toán* |
 | Giao dịch gửi lặp | Chạy 2 lần với `--txid 777` | Lần 2 bị bỏ qua, không cộng tiền lần nữa |
 | Sai khóa | Đặt `CASSO_SECURE_KEY` khác khóa của ứng dụng | HTTP 401 |
 | Nội dung không khớp | `--content "chuyen khoan linh tinh" --amount 10000` | Giao dịch được lưu, không gắn hóa đơn |
 | Webhook định dạng cũ | Thêm `--legacy`, đặt `CASSO_SECURE_TOKEN` | Được xử lý như Webhook V2 |
 | Hủy hóa đơn đã thu tiền | Mở danh sách hóa đơn | Nút Hủy bị ẩn; gọi trực tiếp thì bị từ chối kèm thông báo |
 | STAFF truy cập trái quyền | Gọi `/invoices/delete-all` bằng tài khoản `staff` | HTTP 403 |

 Kiểm tra thuật toán ký bằng dữ liệu mẫu chính thức của Casso: `python tools/simulate_casso_webhook.py --selftest`.

### 6. Chạy với Casso thật (tùy chọn)

 1. Mở đường hầm HTTPS: `ngrok http 8080`, được địa chỉ `https://xxxx.ngrok-free.app` (giữ nguyên cửa sổ ngrok; trang `http://127.0.0.1:4040` cho xem từng request Casso gửi tới).
 2. Đăng ký Casso, **liên kết tài khoản ngân hàng** nhận tiền. Vào **Tích hợp → Thêm tích hợp → Webhook V2** (nếu không còn thì chọn **Webhook**), chọn tài khoản ngân hàng.
 3. Điền Webhook URL: `https://xxxx.ngrok-free.app/api/casso/webhook`. Sao chép **Key bảo mật** Casso cấp vào `CASSO_SECURE_KEY`, rồi **chạy lại** ứng dụng.
 4. Bấm **Gọi thử**: kết quả đúng là HTTP 200 và bảng `payment_transactions` có dòng ghi chú "Không khớp hóa đơn nào" (giao dịch thử không có mã hóa đơn). Sau đó bấm **Lưu** tích hợp.
 5. Lập hóa đơn nhỏ, quét QR và chuyển tiền thật **từ một tài khoản khác**, giữ nguyên nội dung `HD<id>`. Hóa đơn sẽ tự chuyển sang *Đã thanh toán* sau vài giây.

## NGUYÊN LÝ CƠ BẢN

### TÍCH HỢP HỆ THỐNG

- Các thành phần phần cứng:

  |Thành phần|Vai trò|
  |--|--|
  |Máy chủ ứng dụng|Chạy Spring Boot và MySQL (có thể tách riêng)|
  |Máy trạm nhân viên|Trình duyệt web để lập hóa đơn, xem mã QR|
  |Điện thoại khách hàng|Ứng dụng ngân hàng để quét QR và chuyển khoản|
  |Máy dev (khi test)|Chạy ngrok và công cụ giả lập Python|

- Các thành phần phần mềm:

  |Thành phần|Vai trò|Nằm trên|
  |--|--|--|
  |Front-end Thymeleaf + JavaScript|Hiển thị giao diện, hiển thị QR, hỏi trạng thái thanh toán mỗi 3 giây|Trình duyệt (HTML do máy chủ ứng dụng sinh ra)|
  |Controller / Service / Repository|Xử lý nghiệp vụ bán lẻ, truy cập CSDL|Máy chủ ứng dụng|
  |`PaymentController`, `CassoVerifier`, `PaymentService`, `JsonLite`|Nhận webhook, xác thực chữ ký, đối chiếu giao dịch với hóa đơn|Máy chủ ứng dụng|
  |Spring Security|Đăng nhập, phân quyền ADMIN/STAFF; mở riêng endpoint webhook|Máy chủ ứng dụng|
  |MySQL|Lưu sản phẩm, hóa đơn, giao dịch thanh toán, nhật ký|Máy chủ CSDL|
  |VietQR (`img.vietqr.io`)|Sinh ảnh mã QR từ URL|Dịch vụ cloud|
  |Casso|Phát hiện tiền vào tài khoản ngân hàng, gửi webhook|Dịch vụ cloud|

- Phân quyền:

  |Chức năng|ADMIN|STAFF|
  |--|:-:|:-:|
  |Đăng nhập, Dashboard; xem, lập hóa đơn; xem QR thanh toán|✔|✔|
  |Hủy hóa đơn, xóa toàn bộ hóa đơn|✔|✖|
  |Quản lý sản phẩm, danh mục, nhập kho; xem nhật ký `/audit`|✔|✖|
  |`POST /api/casso/webhook` (Casso gọi vào)|Công khai, xác thực bằng chữ ký / secure-token||

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    actor Staff as Nhân viên
    participant UI as Trình duyệt (Thymeleaf)
    participant App as Spring Boot
    participant DB as MySQL
    participant QR as VietQR
    participant Bank as Ngân hàng
    participant Casso as Casso

    Staff->>UI: Mở chi tiết hóa đơn
    UI->>App: GET /invoices/{id}
    App->>DB: Đọc hóa đơn
    DB-->>App: Dữ liệu hóa đơn
    App-->>UI: HTML kèm URL ảnh QR (số tiền, nội dung HD{id})
    UI->>QR: Tải ảnh QR

    Customer->>Bank: Quét QR và chuyển khoản
    Bank-->>Casso: Ghi nhận giao dịch tiền vào
    Casso->>App: POST /api/casso/webhook (X-Casso-Signature)
    App->>App: Xác thực chữ ký HMAC-SHA512
    App->>DB: Giao dịch đã xử lý chưa? (casso_id)
    App->>DB: Khớp mã HD{id}, cập nhật hóa đơn, ghi nhật ký
    App-->>Casso: HTTP 200

    loop mỗi 3 giây
        UI->>App: GET /invoices/{id}/payment-status
        App-->>UI: paid = true / false
    end
    UI->>UI: Tải lại, hiện "Đã thanh toán"
```

### CÁC THUẬT TOÁN CƠ BẢN

- **Xác thực chữ ký webhook (Casso Webhook V2)** bằng HMAC-SHA512, để chắc chắn request do Casso gửi và nội dung không bị sửa:
  1. Đọc header `X-Casso-Signature: t=<timestamp>,v1=<chữ ký hex>`.
  2. Sắp xếp các khóa JSON tăng dần ở mọi cấp, sinh chuỗi JSON gọn không khoảng trắng (canonical JSON).
  3. Ghép `t + "." + chuỗi_JSON`, tính `HMAC-SHA512` với khóa bí mật, đổi sang hex.
  4. So sánh với `v1` bằng phép so sánh thời gian cố định (`MessageDigest.isEqual`); khác nhau thì trả `401`.
  5. Với Webhook cũ: so header `secure-token` với khóa cấu hình. Chưa cấu hình khóa nào thì từ chối tất cả (fail-closed). Khóa được cắt khoảng trắng thừa; khi thất bại, ứng dụng ghi log độ dài khóa đang dùng (không ghi khóa) để dễ gỡ lỗi.
  - Đã đối chiếu với bộ dữ liệu mẫu chính thức của Casso và kiểm tra chéo Java ↔ Python (có tiếng Việt, ký tự đặc biệt). Việc đọc/ghi JSON do lớp `JsonLite` đảm nhiệm, không phụ thuộc phiên bản Jackson.

- **Khớp giao dịch với hóa đơn**: tìm `HD(\d{1,9})` trong nội dung chuyển khoản (không phân biệt hoa/thường, vì ngân hàng có thể đổi định dạng nội dung); `paidAmount += amount`; nếu `paidAmount ≥ total` thì *Đã thanh toán*, ngược lại *Thanh toán thiếu*.
  - Không tìm thấy hóa đơn: lưu giao dịch với ghi chú để đối soát.
  - Hóa đơn đã hủy: lưu giao dịch kèm ghi chú cần hoàn tiền thủ công, không thay đổi hóa đơn.
  - Giao dịch có số tiền không dương (tiền ra): bỏ qua.
  - Toàn bộ xử lý một webhook nằm trong một transaction CSDL và được ghi nhật ký.

- **Chống xử lý trùng (idempotency)**: Casso có thể gọi lại cùng một giao dịch. Cột `payment_transactions.casso_id` có ràng buộc `UNIQUE`; đã có thì bỏ qua, không cộng tiền lần nữa.

- **Tạo mã VietQR**: ghép URL `https://img.vietqr.io/image/<BANK_ID>-<SỐ_TK>-compact2.png?amount=<VND>&addInfo=HD<id>&accountName=<TÊN>`. `amount` là số tiền còn phải thanh toán (tổng hóa đơn trừ số đã nhận).

- **Cập nhật giao diện**: JavaScript gọi `GET /invoices/{id}/payment-status` mỗi 3 giây; khi `paid = true` thì tải lại trang (không dùng WebSocket).

- **Bảo vệ hóa đơn đã thu tiền**: `InvoiceService.cancelInvoice` từ chối hủy khi `paid_amount > 0`; giao diện ẩn nút Hủy. Tránh tình huống hóa đơn bị hủy, hàng hoàn kho, trong khi tiền của khách vẫn nằm trong tài khoản.

- **Quy tắc nghiệp vụ bán lẻ**:
  - Lập hóa đơn: kiểm tra tồn kho, lấy giá bán hiện hành, tính thành tiền, trừ kho trong cùng một transaction. Hủy hóa đơn: hoàn hàng về kho.
  - Nhập kho: cộng tồn kho, cập nhật giá nhập và ngày nhập của sản phẩm.
  - Dashboard: doanh thu = tổng hóa đơn *Đã lập* (lọc được theo khoảng ngày); thuế tạm tính = 1,5% doanh thu; doanh thu sau thuế = doanh thu − thuế; cảnh báo sản phẩm tồn kho ≤ 10.

### THIẾT KẾ CƠ SỞ DỮ LIỆU

- Sơ đồ quan hệ thực thể (phần in đậm trong bảng bên dưới là phần được bổ sung cho thanh toán):

```mermaid
erDiagram
    CATEGORIES ||--o{ PRODUCTS : classifies
    PRODUCTS ||--o{ INVOICE_DETAILS : sold_in
    PRODUCTS ||--o{ IMPORT_DETAILS : imported_in
    INVOICES ||--|{ INVOICE_DETAILS : contains
    IMPORT_RECEIPTS ||--|{ IMPORT_DETAILS : contains
    INVOICES |o--o{ PAYMENT_TRANSACTIONS : receives

    CATEGORIES {
        long id PK
        string name
    }
    PRODUCTS {
        long id PK
        string name
        double price
        double import_price
        date import_date
        date expiry_date
        int quantity
        string description
        long category_id FK
    }
    IMPORT_RECEIPTS {
        long id PK
        string supplier_name
        date import_date
        double total
    }
    IMPORT_DETAILS {
        long id PK
        long receipt_id FK
        long product_id FK
        int quantity
        double import_price
        double amount
    }
    INVOICES {
        long id PK
        date invoice_date
        double total
        string status
        string payment_status
        double paid_amount
        datetime paid_at
    }
    INVOICE_DETAILS {
        long id PK
        long invoice_id FK
        long product_id FK
        int quantity
        double price
        double subtotal
    }
    PAYMENT_TRANSACTIONS {
        long id PK
        long casso_id UK
        string reference
        string description
        long amount
        long invoice_id
        string note
        datetime received_at
    }
    USERS {
        long id PK
        string username UK
        string password
        string role
    }
    AUDIT_LOGS {
        long id PK
        string username
        string action
        string description
        datetime created_at
    }
    TAX_CONFIG {
        long id PK
        double tax_rate
    }
```

- Giải thích các bảng và trường quan trọng:

  |Bảng|Trường|Ý nghĩa|
  |--|--|--|
  |`invoices`|`status`|Trạng thái nghiệp vụ: *Đã lập* / *Đã hủy*|
  |`invoices`|**`payment_status`**|**Mới.** *Chưa thanh toán* / *Thanh toán thiếu* / *Đã thanh toán* (giá trị trống hiểu là chưa thanh toán)|
  |`invoices`|**`paid_amount`**|**Mới.** Tổng số tiền đã nhận, cộng dồn qua các giao dịch|
  |`invoices`|**`paid_at`**|**Mới.** Thời điểm nhận đủ tiền|
  |`payment_transactions`|**`casso_id`**|**Bảng mới.** Mã giao dịch do Casso cấp, ràng buộc `UNIQUE` để chống xử lý trùng|
  |`payment_transactions`|`reference`|Mã giao dịch phía ngân hàng|
  |`payment_transactions`|`description`|Nội dung chuyển khoản (chứa mã `HD<id>`)|
  |`payment_transactions`|`amount`|Số tiền giao dịch (VND)|
  |`payment_transactions`|`invoice_id`|Hóa đơn khớp được; để trống nếu không khớp (không có khóa ngoại cứng)|
  |`payment_transactions`|`note`|Kết quả xử lý, ví dụ "Không khớp hóa đơn nào"|
  |`products`|`quantity`|Tồn kho; giảm khi lập hóa đơn, tăng khi nhập kho hoặc hủy hóa đơn|
  |`users`|`role`|`ADMIN` hoặc `STAFF`|
  |`audit_logs`|`username`, `action`|Người thực hiện (`CASSO` cho thanh toán tự động) và loại thao tác|

  Các cột thanh toán mới cho phép `NULL` nên dữ liệu hóa đơn cũ vẫn dùng bình thường.

- Cấu trúc file cấu hình `src/main/resources/application.properties` (phần thanh toán; giá trị nhạy cảm đọc từ biến môi trường):

  ``` properties
  # Webhook V2 của Casso: kiểm tra chữ ký X-Casso-Signature
  casso.secure-key=${CASSO_SECURE_KEY:}
  # Webhook (cũ) của Casso: so với header secure-token
  casso.secure-token=${CASSO_SECURE_TOKEN:}

  # Tài khoản nhận tiền (dùng để vẽ mã VietQR)
  payment.bank-id=${BANK_ID:}
  payment.account-no=${BANK_ACCOUNT_NO:}
  payment.account-name=${BANK_ACCOUNT_NAME:}
  # Tiền tố nội dung chuyển khoản: hóa đơn id 12 -> HD12
  payment.prefix=HD
  ```

### CÁC PAYLOAD

- Webhook Casso gọi vào ứng dụng, `POST /api/casso/webhook`, header `X-Casso-Signature: t=<timestamp>,v1=<hex>` (cấu trúc theo dữ liệu Casso Webhook V2 thực tế, giá trị là dữ liệu giả):

  ``` json
  {
    "error": 0,
    "data": {
      "id": 1234567,
      "reference": "FT26123456",
      "description": "NGUYEN VAN A chuyen khoan HD12",
      "amount": 50000,
      "runningBalance": 25050000,
      "transactionDateTime": "2026-12-09 15:36:21",
      "booking_date": "2026-12-09",
      "accountNumber": "0123456789",
      "bankName": "MBBank",
      "bankAbbreviation": "MBB",
      "currency": "",
      "virtualAccountNumber": "",
      "virtualAccountName": "",
      "counterAccountName": "NGUYEN VAN A",
      "counterAccountNumber": "",
      "counterAccountBankId": "",
      "counterAccountBankName": ""
    }
  }
  ```

- Webhook định dạng cũ: header `secure-token: <khóa>`, trường `data` là **mảng** các giao dịch, dùng `tid` thay cho `reference`:

  ``` json
  { "error": 0, "data": [ { "id": 1234567, "tid": "FT26123456", "description": "chuyen khoan HD12", "amount": 50000, "when": "2026-12-09 15:36:21" } ] }
  ```

- Phản hồi của ứng dụng cho webhook (trường `success` phục vụ chế độ Strict mode của Casso):

  |Tình huống|HTTP|Body|
  |--|--:|--|
  |Xử lý xong|200|`{"success":true,"message":"OK","results":["Đã ghi nhận vào hóa đơn → Đã thanh toán"]}`|
  |Sai chữ ký / token|401|`{"success":false,"message":"Sai chữ ký / secure-token"}`|
  |Body không phải JSON|400|`{"success":false,"message":"JSON không hợp lệ"}`|

- API nội bộ cho trang hóa đơn (cần đăng nhập), `GET /invoices/{id}/payment-status`:

  ``` json
  { "paid": true, "status": "Đã thanh toán", "paidAmount": 50000 }
  ```

- URL ảnh mã VietQR (do ứng dụng tạo, trình duyệt tải từ VietQR):

  ``` text
  https://img.vietqr.io/image/MBBank-0123456789-compact2.png?amount=50000&addInfo=HD12&accountName=NGUYEN+VAN+A
  ```

- Tham số công cụ giả lập `tools/simulate_casso_webhook.py`:

  |Tham số|Ý nghĩa|
  |--|--|
  |`--invoice <id>`|Hóa đơn cần thanh toán (nội dung chuyển khoản sẽ là `HD<id>`)|
  |`--amount <VND>`|Số tiền chuyển|
  |`--content "<text>"`|Tự đặt nội dung chuyển khoản (ghi đè `--invoice`)|
  |`--txid <số>`|Mã giao dịch Casso; gửi lại cùng mã để thử chống trùng|
  |`--legacy`|Dùng định dạng Webhook cũ (header `secure-token`)|
  |`--url <địa chỉ>`|Địa chỉ webhook, mặc định `http://localhost:8080/api/casso/webhook`|
  |`--selftest`|Kiểm tra thuật toán ký với dữ liệu mẫu chính thức của Casso|

### ĐẶC TẢ HÀM

  ``` java
  // PaymentController: nhận webhook từ Casso
  /**
   *  Endpoint Casso gọi vào mỗi khi có giao dịch tiền vào. Công khai nhưng được bảo vệ bằng chữ ký.
   *  @param  rawBody       Nội dung JSON thô của request
   *  @param  signature     Header X-Casso-Signature (Webhook V2), có thể null
   *  @param  secureToken   Header secure-token (Webhook cũ), có thể null
   *  @return 200 nếu xử lý xong, 400 nếu JSON sai, 401 nếu xác thực thất bại
   */
  ResponseEntity<Map<String, Object>> webhook(String rawBody, String signature, String secureToken);

  /**
   *  Trang hóa đơn dùng hàm này để biết khách đã thanh toán chưa.
   *  @param  id  Mã hóa đơn
   *  @return {paid, status, paidAmount}
   */
  Map<String, Object> paymentStatus(Long id);

  // CassoVerifier: xác thực request
  /**
   *  Chọn cách xác thực theo header có mặt: X-Casso-Signature (V2) hoặc secure-token (cũ).
   *  Chưa cấu hình khóa thì trả false. Khi thất bại ghi log chẩn đoán (không ghi khóa).
   */
  boolean verify(Map<String, Object> body, String signatureHeader, String tokenHeader);

  /**
   *  Kiểm tra chữ ký HMAC-SHA512 của Casso Webhook V2.
   *  @param  body             JSON đã parse
   *  @param  signatureHeader  Giá trị "t=<timestamp>,v1=<hex>"
   *  @param  key              Key bảo mật của tích hợp
   */
  static boolean verifyV2(Map<String, Object> body, String signatureHeader, String key);

  // JsonLite: JSON không phụ thuộc thư viện ngoài
  Map<String, Object> parseObject(String text);   // đọc JSON object (số được giữ dạng BigDecimal)
  String canonical(Object value);                 // sinh JSON gọn, khóa sắp xếp A→Z ở mọi cấp, escape như JSON.stringify

  // PaymentService: nghiệp vụ thanh toán
  /**
   *  Tạo thông tin hiển thị trên trang hóa đơn: URL mã QR, số tài khoản, số tiền còn phải trả, nội dung HD<id>.
   *  Nếu chưa cấu hình BANK_ID / BANK_ACCOUNT_NO thì không có URL QR.
   */
  PaymentInfo info(Invoice invoice);

  /**
   *  Xử lý một webhook đã xác thực (data là object hoặc mảng) trong một transaction:
   *  chống trùng theo casso_id, bỏ qua tiền ra, khớp mã HD<id>, cộng dồn paidAmount,
   *  cập nhật paymentStatus / paidAt, lưu PaymentTransaction, ghi nhật ký.
   *  @return Danh sách kết quả xử lý của từng giao dịch
   */
  @Transactional
  List<String> processWebhook(Map<String, Object> body);

  // InvoiceService
  /**
   *  Hủy hóa đơn: hoàn hàng về kho, đổi trạng thái "Đã hủy".
   *  @throws RuntimeException nếu hóa đơn đã nhận tiền (paidAmount > 0)
   */
  @Transactional
  void cancelInvoice(Long id);
  ```

  ``` python
  # tools/simulate_casso_webhook.py
  def canonical(obj) -> str: ...        # JSON gọn, sort_keys, không escape Unicode - đúng quy định ký của Casso
  def sign_v2(body, key, timestamp=None) -> str: ...   # trả về "t=<timestamp>,v1=<hex HMAC-SHA512>"
  ```

### PHÁT SINH

- __Lỗi: Casso "Gọi thử" báo Thất bại, HTTP 401 "Sai chữ ký / secure-token"__
  - Chi tiết: ứng dụng nhận được request qua ngrok nhưng từ chối xác thực dù đã dán đúng Key bảo mật vào `application.properties`.
  - Nguyên nhân: biến môi trường `CASSO_SECURE_KEY=test-key-123` (đặt từ lúc test giả lập trong Run Configuration của Eclipse) được Spring Boot ưu tiên hơn `application.properties`. Log chẩn đoán cho thấy độ dài khóa đang dùng là 12 ký tự, không phải khóa Casso.
  - Giải pháp: sửa giá trị biến môi trường, chạy lại ứng dụng. Đã bổ sung `trim()` khóa và log chẩn đoán (độ dài khóa, đầu chữ ký, chuỗi JSON chuẩn hóa) trong `CassoVerifier` để xác định nhanh nguyên nhân.

- __Lỗi: Eclipse báo 11 lỗi biên dịch trong `PaymentService`, `PaymentController` (`PAID`, `getPaidAmount()`, `isPaid()`... is undefined)__
  - Chi tiết: các hàm và hằng số về thanh toán không tìm thấy.
  - Nguyên nhân: file `Invoice.java` trong project vẫn là bản cũ, chưa có các trường thanh toán.
  - Giải pháp: thay bằng bản có `paymentStatus`, `paidAmount`, `paidAt`, rồi Clean project.

- __Lỗi: Eclipse "Could not find or load main class ...RetailTaxManagementApplication"__
  - Chi tiết: không chạy được ứng dụng sau khi import lại project; một cấu hình Run còn trỏ vào lớp thư viện ANTLR (`PredictionMode.AltAndContextMap`) và project cũ không còn tồn tại.
  - Nguyên nhân: Run Configuration cũ trỏ tới project đã xóa/đổi tên; nhiều khả năng đường dẫn thư mục có dấu và khoảng trắng cũng gây khó khăn.
  - Giải pháp: xóa cấu hình Run cũ, đổi tên thư mục sang đường dẫn không dấu, import lại và chạy bằng cách chuột phải `RetailTaxManagementApplication.java` → Run As → Java Application.

- __Lỗi: Trang hóa đơn không hiện mã QR__
  - Chi tiết: khung thanh toán chỉ có dòng chữ đỏ "Chưa cấu hình tài khoản ngân hàng", hoặc không có khung.
  - Nguyên nhân: chưa khai `BANK_ID` / `BANK_ACCOUNT_NO`; hoặc `invoice-detail.html` vẫn là bản cũ.
  - Giải pháp: khai đủ biến môi trường và chạy lại; thay file giao diện bản mới.

- __Lỗi: STAFF vẫn hủy và xóa được hóa đơn__ (đã sửa)
  - Chi tiết: giao diện ẩn nút nhưng gọi thẳng `/invoices/cancel/{id}` hoặc `/invoices/delete-all` vẫn thực hiện được.
  - Nguyên nhân: `SecurityConfig` có hai quy tắc `requestMatchers("/invoices/**")` liền nhau; Spring Security chỉ áp dụng quy tắc khớp đầu tiên (STAFF + ADMIN), quy tắc "chỉ ADMIN" không bao giờ có tác dụng.
  - Giải pháp: đặt quy tắc ADMIN cho `/invoices/cancel/**` và `/invoices/delete-all` **trước** quy tắc chung.

- __Lỗi: Lợi nhuận trên Dashboard bị tính sai__ (chưa xử lý)
  - Chi tiết: giá vốn hàng đã bán luôn bằng 0 nên lợi nhuận bằng doanh thu trừ thuế.
  - Nguyên nhân: `DashboardController` so sánh trạng thái hóa đơn với `"ACTIVE"`, trong khi giá trị thật là `"Đã lập"` / `"Đã hủy"`.
  - Giải pháp: đổi điều kiện thành `"Đã lập"` (chưa áp dụng).

- __Hạn chế: bảo mật tài khoản__ (kế thừa từ mã nguồn gốc, chưa xử lý)
  - Chi tiết: mật khẩu lưu dạng thô, CSRF đang tắt.
  - Nguyên nhân: dùng `NoOpPasswordEncoder` và `csrf.disable()`.
  - Giải pháp: chuyển sang BCrypt (băm lại mật khẩu cũ), bật lại CSRF và chỉ miễn riêng `/api/casso/webhook`.

- __Hạn chế: đối soát và hoàn tiền__ (chưa xử lý)
  - Chi tiết: giao dịch không khớp hóa đơn, chuyển dư, hóa đơn đã hủy sau khi nhận tiền chỉ được ghi vào `payment_transactions`; chưa có màn hình gán thủ công, chưa có hoàn tiền tự động.
  - Nguyên nhân: nằm ngoài phạm vi đã triển khai.
  - Giải pháp: bổ sung màn hình đối soát cho ADMIN và quy trình hoàn tiền.

- __Hạn chế khác__
  - Thuế tạm tính dùng tỷ lệ cố định 1,5% trong mã nguồn, chưa cấu hình được từ giao diện (dù có sẵn `TaxConfig`).
  - Địa chỉ ngrok bản miễn phí đổi sau mỗi lần chạy lại: phải cập nhật Webhook URL trên Casso. Nên dùng tên miền cố định khi triển khai thật.
  - Casso công bố tài liệu API V2 dừng từ 31/12/2026; cần kiểm tra loại webhook còn được cung cấp. Ứng dụng nhận được cả hai định dạng (V2 có chữ ký và Webhook cũ).
  - Chưa có bộ kiểm thử tự động; thuật toán ký được kiểm chứng bằng dữ liệu mẫu chính thức của Casso và công cụ giả lập. Việc mở rộng sang SePay, payOS chưa được kiểm thử.

## KẾT QUẢ

Đã kiểm thử từ đầu đến cuối: webhook giả lập với nhiều tình huống, nút "Gọi thử" của Casso và một giao dịch chuyển khoản thật (số tiền nhỏ) qua Casso Webhook V2; hóa đơn tự chuyển sang *Đã thanh toán*.

 - Hóa đơn hiển thị mã VietQR và nội dung chuyển khoản, chờ thanh toán:\
   ![Hóa đơn có mã QR](docs/images/01-invoice-qr.png)
 - Hóa đơn tự chuyển sang **Đã thanh toán** sau khi tiền vào tài khoản:\
   ![Hóa đơn đã thanh toán](docs/images/02-invoice-paid.png)
 - Casso gửi webhook, ứng dụng trả HTTP 200 (xem ở trang giám sát của ngrok hoặc lịch sử sự kiện của Casso):\
   ![Webhook trả 200](docs/images/03-webhook-200.png)
 - Nhật ký thao tác ghi nhận sự kiện thanh toán từ Casso:\
   ![Nhật ký thanh toán](docs/images/04-audit-log.png)
 - Các màn hình quản lý:\
   ![Dashboard](docs/images/10-dashboard.png)
   ![Sản phẩm](docs/images/11-products.png)
   ![Nhập kho](docs/images/12-imports.png)
   ![Hóa đơn](docs/images/13-invoices.png)
   ![Nhật ký](docs/images/14-audit.png)

> Khi chụp ảnh, che hoặc không để lộ khóa bí mật, số tài khoản ngân hàng thật và địa chỉ ngrok.
