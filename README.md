
## Hướng dẫn sử dụng

### Yêu cầu

* Java JDK 21.
* Maven.
* Thư mục dự án được lưu trên máy với tên đầy đủ và không thiếu các thư mục `src` và `pom.xml`.
* File cấu hình `neon.env` chứa thông tin kết nối cơ sở dữ liệu.

### Tải và cấu hình dự án

1. Tải mã nguồn từ GitHub bằng nút **Code > Download ZIP**, sau đó giải nén; hoặc chạy:
   ```bash
   git clone <đường-dẫn-repository-của-dự-án>
   cd lms-project-oop
   ```
2. Đặt file `neon.env` ở thư mục gốc của dự án, tức là cùng cấp với `pom.xml`. File này không nằm trong phần hướng dẫn nguồn công khai: nếu khi tải dự án về máy bạn không có `neon.env`, hãy liên hệ người tạo dự án (chúng tôi) để được cung cấp file và hướng dẫn sử dụng hợp lệ.
3. Không đổi tên hoặc di chuyển `neon.env`. Nội dung cấu hình của file cần có các khóa `DB_URL`, `DB_USER` và `DB_PASSWORD`.

### Chạy chương trình

**Cách 1: Dùng Eclipse**

1. Mở Eclipse, chọn **File > Import > Existing Maven Projects**.
2. Chọn thư mục gốc `lms-project-oop` rồi nhấn **Finish**.
3. Chờ Maven tải các thư viện phụ thuộc.
4. Mở `src/lms/LMS.java`, nhấn chuột phải và chọn **Run As > Java Application**.

**Cách 2: Dùng Maven**

1. Mở terminal tại thư mục gốc của dự án.
2. Tải và biên dịch thư viện:
   ```bash
   mvn compile
   ```
3. Chạy ứng dụng bằng IDE (khuyến nghị Eclipse/VS Code) vì dự án là ứng dụng Java Swing có giao diện đồ họa.

Khi ứng dụng khởi động, màn hình **Đăng nhập** sẽ xuất hiện. Nhập tên đăng nhập và mật khẩu do người quản trị hoặc nhân viên tạo cho tài khoản của bạn, sau đó nhấn **Đăng nhập**.

### Sử dụng theo vai trò

* **Người mượn (Borrower):** tìm sách theo tên, tác giả hoặc chủ đề; đặt giữ sách đang được mượn; xem thông tin cá nhân, sách đang mượn, yêu cầu giữ và lịch sử mượn.
* **Nhân viên lưu hành (Clerk):** thực hiện các thao tác của người mượn, đồng thời cho mượn hoặc nhận lại sách, gia hạn phiếu mượn, ghi nhận phạt đã thanh toán, và thêm/cập nhật thông tin người mượn.
* **Thủ thư (Librarian):** sử dụng các chức năng lưu hành và quản lý danh mục sách như thêm, sửa hoặc xóa sách.
* **Quản trị viên (Administrator):** quản lý tài khoản Clerk và Librarian, xem lịch sử sách đã phát hành và xem danh mục sách.

Hãy sử dụng các bảng, nút và menu trên giao diện tương ứng với vai trò của tài khoản. Sau khi hoàn tất, đóng cửa sổ ứng dụng hoặc đăng xuất để kết thúc phiên làm việc.

### Khi gặp lỗi

* Nếu thông báo không tải được file hoặc thông tin kết nối: kiểm tra `neon.env` có nằm cùng cấp với `pom.xml` và tên file không bị đổi.
* Nếu Maven báo thiếu thư viện: chạy lại `mvn compile` hoặc tải phụ thuộc bằng Eclipse.
* Nếu không đăng nhập được: kiểm tra tài khoản và vai trò trong cơ sở dữ liệu, hoặc liên hệ người tạo dự án để được hỗ trợ.
