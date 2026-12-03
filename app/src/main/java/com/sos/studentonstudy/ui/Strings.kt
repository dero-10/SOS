package com.sos.studentonstudy.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.sos.studentonstudy.data.AppLanguage
import androidx.compose.material3.Text as MaterialText

internal val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.English }

/**
 * Translates a UI string into the current language. The app's strings are English in code and
 * looked up here, so a string with no entry simply stays English.
 */
@Composable
@ReadOnlyComposable
internal fun tr(text: String): String = translate(text, LocalAppLanguage.current)

internal fun translate(text: String, language: AppLanguage): String {
    if (language == AppLanguage.English) return text
    INDONESIAN[text]?.let { return it }
    for ((pattern, replacement) in INDONESIAN_PATTERNS) {
        if (pattern.matches(text)) return pattern.replace(text, replacement)
    }
    return text
}

/**
 * Drop-in replacement for Material's `Text` that translates its string first.
 * Files import this instead of `androidx.compose.material3.Text`.
 */
@Composable
internal fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current
) {
    MaterialText(
        tr(text), modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration,
        textAlign, lineHeight, overflow, softWrap, maxLines, minLines, onTextLayout, style
    )
}

@Composable
internal fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current
) {
    MaterialText(
        text, modifier, color, fontSize, fontStyle, fontWeight, fontFamily, letterSpacing, textDecoration,
        textAlign, lineHeight, overflow, softWrap, maxLines, minLines, emptyMap(), onTextLayout, style
    )
}

private val INDONESIAN_PATTERNS = listOf(
    Regex("Replies \\((\\d+)\\)") to "Balasan ($1)",
    Regex("Due (.+)") to "Tenggat $1",
    Regex("(.+) added to your balance") to "$1 ditambahkan ke saldo Anda",
    Regex("(.+) withdrawn") to "$1 ditarik",
    Regex("You only have (.+)") to "Saldo Anda hanya $1",
    Regex("Budget is higher than your balance \\((.+)\\)") to "Budget melebihi saldo Anda ($1)",
    Regex("\"(.+)\" is not allowed\\. SOS is for study help only") to "\"$1\" tidak diizinkan. SOS hanya untuk bantuan belajar",
    Regex("Password must be at least (\\d+) characters") to "Kata sandi minimal $1 karakter",
    Regex("Sent to (.+) · (.+)") to "Dikirim ke $1 · $2",
    Regex("You posted a request · (.+)") to "Anda memposting request · $1",
    Regex("Say hello to (.+)") to "Sapa $1",
    Regex("Remove (.+)") to "Hapus $1",
    Regex("(\\d+) answers?") to "$1 jawaban",
    Regex("(\\d+) minutes? ago") to "$1 menit lalu",
    Regex("(\\d+) hours? ago") to "$1 jam lalu",
    Regex("(\\d+) days? ago") to "$1 hari lalu",
    Regex("(\\d+) weeks? ago") to "$1 minggu lalu",
    Regex("Sent to (.+)") to "Dikirim ke $1",
    Regex("(.+) ago") to "$1 lalu"
)

private val INDONESIAN = mapOf(
    // Second Figma revision: onboarding, setup, Home, History, Create Request, Profile settings
    "Login to your Account" to "Masuk ke Akun Anda",
    "Or sign in with" to "Atau masuk dengan",
    "Or sign up with" to "Atau daftar dengan",
    "Sign In" to "Masuk",
    "Sign Up" to "Daftar",
    "Log in" to "Masuk",
    "Create your Account" to "Buat Akun Anda",
    "Confirm Password" to "Konfirmasi Kata Sandi",
    "Google sign-in is not available yet" to "Masuk dengan Google belum tersedia",
    "LinkedIn sign-in is not available yet" to "Masuk dengan LinkedIn belum tersedia",
    "Skip" to "Lewati",
    "Get Started" to "Mulai",
    "Stuck? Get help in minutes." to "Buntu? Dapatkan bantuan dalam hitungan menit.",
    "Post your question and get answers from verified students, mentors, and teachers. Know something? Help others and earn rewards." to "Posting pertanyaanmu dan dapatkan jawaban dari mahasiswa, mentor, dan pengajar terverifikasi. Punya ilmu? Bantu orang lain dan dapatkan hadiah.",
    "How do I make a UI Kit?" to "Bagaimana cara membuat UI Kit?",
    "Start with colors & type as variables, then build components with variants." to "Mulai dari warna & tipografi sebagai variabel, lalu buat komponen dengan varian.",
    "Answer accepted · +IDR 15,000" to "Jawaban diterima · +IDR 15,000",
    "Continue" to "Lanjut",
    "Who are you?" to "Siapa kamu?",
    "Choose the role that fits you best so we can set up S.O.S for you." to "Pilih peran yang paling sesuai agar kami bisa menyiapkan S.O.S untukmu.",
    "Student" to "Mahasiswa",
    "Mentor" to "Mentor",
    "Teacher" to "Pengajar",
    "Ask questions and get help with assignments, projects, and exams." to "Ajukan pertanyaan dan dapatkan bantuan untuk tugas, proyek, dan ujian.",
    "Share your skills, answer requests, and earn rewards for helping." to "Bagikan keahlianmu, jawab request, dan dapatkan hadiah karena membantu.",
    "Guide students in your subjects and share verified learning material." to "Bimbing mahasiswa di bidangmu dan bagikan materi belajar terverifikasi.",
    "You can switch roles later in Settings." to "Kamu bisa mengganti peran nanti di Pengaturan.",
    "Connect to Your LinkedIn Account" to "Hubungkan Akun LinkedIn Anda",
    "Paste the link to your public LinkedIn profile. We never ask for your LinkedIn password." to "Tempel tautan profil LinkedIn publikmu. Kami tidak pernah meminta kata sandi LinkedIn-mu.",
    "Connect" to "Hubungkan",
    "Your LinkedIn is connected" to "LinkedIn Anda terhubung",
    "We added your LinkedIn link to your profile so others can see your experience." to "Kami menambahkan tautan LinkedIn ke profilmu agar orang lain bisa melihat pengalamanmu.",
    "Linked" to "Tertaut",
    "Account connected" to "Akun terhubung",
    "Open LinkedIn profile" to "Buka profil LinkedIn",
    "Could not save. Please try again" to "Gagal menyimpan. Silakan coba lagi",
    "Complete your profile" to "Lengkapi profilmu",
    "Tell others who you are. You can change this anytime." to "Beri tahu orang lain siapa kamu. Kamu bisa mengubahnya kapan saja.",
    "Add profile photo" to "Tambah foto profil",
    "Change photo" to "Ganti foto",
    "Profile photo" to "Foto profil",
    "Could not load that photo. Try another one" to "Foto tidak bisa dimuat. Coba foto lain",
    "Full Name" to "Nama Lengkap",
    "Your full name" to "Nama lengkapmu",
    "Choose or type your university" to "Pilih atau ketik universitasmu",
    "Choose university" to "Pilih universitas",
    "e.g. UI/UX intern at a startup, 1 year freelance design" to "mis. magang UI/UX di startup, 1 tahun desain freelance",
    "LinkedIn Profile" to "Profil LinkedIn",
    "Set your expertise" to "Atur keahlianmu",
    "Pick the subjects you can help others with. Choose at least 3." to "Pilih topik yang bisa kamu bantu. Pilih minimal 3.",
    "Search subjects" to "Cari topik",
    "No subjects match your search" to "Tidak ada topik yang cocok",
    "Choose at least 3 subjects" to "Pilih minimal 3 topik",
    "Academic" to "Akademik",
    "Statistics" to "Statistika",
    "Calculus" to "Kalkulus",
    "Physics" to "Fisika",
    "Academic Writing" to "Penulisan Akademik",
    "CV Review" to "Review CV",
    "Interview Prep" to "Persiapan Wawancara",
    "What do you want to learn?" to "Apa yang ingin kamu pelajari?",
    "We'll show you requests and helpers that match your interests. Pick as many as you like." to "Kami akan menampilkan request dan helper yang sesuai minatmu. Pilih sebanyak yang kamu mau.",
    "Mathematics" to "Matematika",
    "Science" to "Sains",
    "Languages" to "Bahasa",
    "Business" to "Bisnis",
    "Stay in the loop" to "Tetap terhubung",
    "Turn on notifications so you never miss a reply or a chance to earn." to "Aktifkan notifikasi agar tidak melewatkan balasan atau kesempatan menghasilkan.",
    "New replies" to "Balasan baru",
    "Know right away when a helper answers your request." to "Langsung tahu saat helper menjawab request-mu.",
    "Help requests" to "Permintaan bantuan",
    "Get alerted when someone needs your expertise." to "Dapatkan pemberitahuan saat seseorang membutuhkan keahlianmu.",
    "Rewards & payments" to "Hadiah & pembayaran",
    "See when your answer is accepted and paid." to "Lihat saat jawabanmu diterima dan dibayar.",
    "Allow Notifications" to "Izinkan Notifikasi",
    "Maybe later" to "Nanti saja",
    "Need Help Fast?" to "Butuh Bantuan Cepat?",
    "Ask anything and get answers from helpers quickly" to "Tanyakan apa saja dan dapatkan jawaban dari helper dengan cepat",
    "Top Helpers" to "Helper Teratas",
    "Top Request" to "Request Teratas",
    "No helpers yet" to "Belum ada helper",
    "Requests from the community will show up here." to "Request dari komunitas akan muncul di sini.",
    "History" to "Riwayat",
    "My Requests" to "Request Saya",
    "My Answers" to "Jawaban Saya",
    "Latest" to "Terbaru",
    "Requests you post or send to a helper will show up here." to "Request yang Anda posting atau kirim ke helper akan muncul di sini.",
    "No answers yet" to "Belum ada jawaban",
    "Requests you answer will show up here." to "Request yang Anda jawab akan muncul di sini.",
    "Answered" to "Terjawab",
    "Floating" to "Menunggu",
    "You answered" to "Anda menjawab",
    "Create Request" to "Buat Request",
    "Subject" to "Subjek",
    "Description" to "Deskripsi",
    "Describe what you need help with" to "Jelaskan apa yang Anda butuhkan",
    "Estimation Time" to "Perkiraan Waktu",
    "Budget" to "Budget",
    "Response" to "Respons",
    "Increase responses" to "Tambah respons",
    "Decrease responses" to "Kurangi respons",
    "Post Request" to "Posting Request",
    "Save Changes" to "Simpan Perubahan",
    "Enter a budget" to "Masukkan budget",
    "Connect LinkedIn" to "Hubungkan LinkedIn",
    "Add link" to "Tambah tautan",
    "LinkedIn connected" to "LinkedIn terhubung",
    "LinkedIn link removed" to "Tautan LinkedIn dihapus",
    "Open profile" to "Buka profil",
    "Remove" to "Hapus",
    "Experience" to "Pengalaman",
    "e.g. UI/UX intern at a startup" to "mis. Magang UI/UX di startup",
    "Enter your LinkedIn profile link, e.g. linkedin.com/in/yourname" to "Masukkan tautan profil LinkedIn Anda, mis. linkedin.com/in/namaanda",
    "Add your LinkedIn profile link so other students can see your background." to "Tambahkan tautan profil LinkedIn Anda agar mahasiswa lain dapat melihat latar belakang Anda.",
    "System" to "Sistem",
    "Display Setting" to "Pengaturan Tampilan",
    "Theme Mode" to "Mode Tema",
    "Font Size" to "Ukuran Font",
    "Light" to "Terang",
    "Dark" to "Gelap",
    "Bright and clean interface" to "Tampilan cerah dan bersih",
    "Easy on the eyes at night" to "Nyaman di mata saat malam",
    "Follows device settings" to "Mengikuti pengaturan perangkat",
    "Small" to "Kecil",
    "Medium" to "Sedang",
    "Large" to "Besar",
    "Balance" to "Saldo",
    "Transaction History" to "Riwayat Transaksi",
    "No transactions yet" to "Belum ada transaksi",
    "Buy credits or withdraw to see them here." to "Beli kredit atau tarik saldo untuk melihatnya di sini.",
    "Bought credits" to "Membeli kredit",
    "Withdrew to bank" to "Menarik ke bank",
    // Navigation
    "Home" to "Beranda", "Explore" to "Jelajahi", "Chat" to "Obrolan", "Recent" to "Terbaru", "Profile" to "Profil",
    // Auth
    "Login" to "Masuk", "Register" to "Daftar", "Logout" to "Keluar", "Log out?" to "Keluar?",
    "Welcome back to Student on Study" to "Selamat datang kembali di Student on Study",
    "Create your Student on Study account" to "Buat akun Student on Study Anda",
    "Create account" to "Buat akun", "Already have an account?" to "Sudah punya akun?",
    "Don't have an account?" to "Belum punya akun?", "Password" to "Kata sandi",
    "Confirm password" to "Konfirmasi kata sandi", "Full name" to "Nama lengkap",
    "Enter your email" to "Masukkan email Anda", "Enter your password" to "Masukkan kata sandi Anda",
    "Enter your name" to "Masukkan nama Anda", "Show password" to "Tampilkan kata sandi",
    "Hide password" to "Sembunyikan kata sandi",
    "Demo account: demo@sos.com / password123" to "Akun demo: demo@sos.com / password123",
    "Email is required" to "Email wajib diisi", "Enter a valid email address" to "Masukkan alamat email yang valid",
    "Password is required" to "Kata sandi wajib diisi", "Passwords do not match" to "Kata sandi tidak cocok",
    "No account found for this email" to "Tidak ada akun dengan email ini", "Incorrect password" to "Kata sandi salah",
    "This email is already registered" to "Email ini sudah terdaftar", "Name is required" to "Nama wajib diisi",
    "You will need to log in again to access your requests." to "Anda perlu masuk lagi untuk mengakses request Anda.",
    // Home
    "Hello," to "Halo,", "Post a Request" to "Posting Request", "Your Balance" to "Saldo Anda",
    "Requests" to "Request", "Urgent" to "Mendesak", "This week" to "Minggu ini", "See all" to "Lihat semua",
    "Recent Requests" to "Request Terbaru", "No requests yet" to "Belum ada request",
    "Post your first request to get help." to "Posting request pertama Anda untuk mendapat bantuan.",
    // Explore
    "Search" to "Cari", "Sort" to "Urutkan",
    "Newest" to "Terbaru", "Nearest deadline" to "Tenggat terdekat", "Highest budget" to "Budget tertinggi",
    "Recommended" to "Direkomendasikan", "Top rated" to "Rating tertinggi", "Most helps" to "Bantuan terbanyak",
    "Clear search" to "Hapus pencarian", "No matching requests" to "Tidak ada request yang cocok",
    "No matching helpers" to "Tidak ada helper yang cocok", "Try a different search or filter." to "Coba pencarian atau filter lain.",
    "Try a different name." to "Coba nama lain.", "Nothing here yet" to "Belum ada apa-apa",
    "Tap + to post a new request." to "Ketuk + untuk memposting request baru.", "Add request" to "Tambah request",
    "Online today" to "Online hari ini", "Verified" to "Terverifikasi",
    // Helper profile
    "Skills" to "Keahlian", "Helps" to "Bantuan", "Reviews" to "Ulasan",
    "Recent Helps" to "Bantuan Terakhir", "No helps yet" to "Belum ada bantuan",
    "Helper not found" to "Helper tidak ditemukan", "This helper is no longer available." to "Helper ini sudah tidak tersedia.",
    // Request detail / form
    "Add Request Details" to "Tambah Detail Request", "Edit Request" to "Ubah Request", "Edit request" to "Ubah request",
    "Delete request" to "Hapus request", "Delete request?" to "Hapus request?", "Delete" to "Hapus",
    "Title" to "Judul", "Input title" to "Masukkan judul", "Request details" to "Detail request",
    "Input text" to "Masukkan teks", "+ Add Attachment" to "+ Tambah Lampiran", "Remove attachment" to "Hapus lampiran",
    "Request image" to "Gambar request", "Estimated time" to "Perkiraan waktu", "Choose estimated time" to "Pilih perkiraan waktu",
    "Fast (< 1 hour)" to "Cepat (< 1 jam)", "Moderate (< 1 day)" to "Sedang (< 1 hari)", "Extended (>1 day)" to "Lama (>1 hari)",
    "Deadline" to "Tenggat", "Today" to "Hari ini", "Tomorrow" to "Besok", "3 days" to "3 hari", "1 week" to "1 minggu",
    "Custom date" to "Tanggal lain", "Increase budget" to "Naikkan budget", "Decrease budget" to "Turunkan budget",
    "Tags" to "Tag", "Send" to "Kirim", "Save" to "Simpan", "Cancel" to "Batal", "Close" to "Tutup", "Back" to "Kembali",
    "Title is required" to "Judul wajib diisi", "Title must be at least 5 characters" to "Judul minimal 5 karakter",
    "Request details are required" to "Detail request wajib diisi",
    "Describe your request in at least 10 characters" to "Jelaskan request Anda minimal 10 karakter",
    "Choose a deadline" to "Pilih tenggat", "Pick at least one tag" to "Pilih minimal satu tag",
    "Post a reply…" to "Tulis balasan…", "No replies yet." to "Belum ada balasan.", "Attach file" to "Lampirkan file",
    "You replied to this request" to "Anda membalas request ini", "You sent your request" to "Anda mengirim request",
    "Request has been sent." to "Request telah dikirim.", "send to helper" to "kirim ke helper",
    // Chat
    "Message" to "Pesan", "No conversations yet" to "Belum ada percakapan", "No matching conversations" to "Tidak ada percakapan yang cocok",
    "Open a helper's profile and tap Chat Helper to start one." to "Buka profil helper dan ketuk Chat Helper untuk memulai.",
    "No messages yet" to "Belum ada pesan", "Sent an attachment" to "Mengirim lampiran", "Just now" to "Baru saja", "Now" to "Sekarang",
    // Recent
    "Earlier this week" to "Awal minggu ini", "Earlier" to "Sebelumnya", "Yesterday" to "Kemarin",
    "Requests you post, send or reply to will show up here." to "Request yang Anda posting, kirim, atau balas akan muncul di sini.",
    // Profile
    "Edit Profile" to "Ubah Profil", "Major" to "Jurusan", "University" to "Universitas",
    "e.g. Product Design" to "mis. Desain Produk",
    "linkedin.com/in/yourname" to "linkedin.com/in/namaanda",
    "Enter a LinkedIn link, e.g. linkedin.com/in/yourname" to "Masukkan tautan LinkedIn, mis. linkedin.com/in/namaanda",
    "Add your LinkedIn link in Edit Profile" to "Tambahkan tautan LinkedIn Anda di Ubah Profil", "Profile saved" to "Profil disimpan",
    "Withdraw" to "Tarik Saldo", "Buy Credits" to "Beli Kredit", "Buy" to "Beli", "Amount (IDR)" to "Jumlah (IDR)", "e.g. 50000" to "mis. 50000",
    "Enter an amount" to "Masukkan jumlah", "Balance changed, please try again" to "Saldo berubah, coba lagi",
    "Adds credits to your SOS balance. This is a demo, no real payment is made." to "Menambah kredit ke saldo SOS Anda. Ini demo, tidak ada pembayaran sungguhan.",
    "Moves money out of your SOS balance. This is a demo, nothing is sent to a bank." to "Memindahkan uang dari saldo SOS Anda. Ini demo, tidak ada yang dikirim ke bank.",
    "Language" to "Bahasa", "Display" to "Tampilan", "Light mode" to "Mode terang", "Dark mode" to "Mode gelap", "Selected" to "Dipilih",
    // Online (Supabase)
    "Incorrect email or password" to "Email atau kata sandi salah",
    "Confirm your email first, then log in" to "Konfirmasi email Anda dulu, lalu masuk",
    "No internet connection. Check your network and try again" to "Tidak ada koneksi internet. Periksa jaringan Anda dan coba lagi",
    "Something went wrong on the server. Please try again" to "Terjadi kesalahan di server. Silakan coba lagi",
    "Account created. Open the link we emailed you, then log in" to "Akun dibuat. Buka tautan yang kami kirim ke email Anda, lalu masuk",
    "Could not save your profile. Check your connection and try again" to "Profil tidak dapat disimpan. Periksa koneksi Anda dan coba lagi",
    "Could not update your balance. Check your connection and try again" to "Saldo tidak dapat diperbarui. Periksa koneksi Anda dan coba lagi",
    "Could not save your request. Check your connection and try again" to "Request tidak dapat disimpan. Periksa koneksi Anda dan coba lagi",
    "Could not delete your request. Check your connection and try again" to "Request tidak dapat dihapus. Periksa koneksi Anda dan coba lagi",
    "Role" to "Peran",
    "Your role" to "Peran Anda",
    "Mentors and teachers are listed under Explore → Helper, so students can chat with them and send them requests." to "Mentor dan pengajar tampil di Explore → Helper, jadi mahasiswa bisa chat dan mengirim request ke mereka.",
    "You are now listed as a helper" to "Anda sekarang tampil sebagai helper",
    "You are no longer listed as a helper" to "Anda tidak lagi tampil sebagai helper",
    "Could not save your role. Check your connection and try again" to "Peran tidak dapat disimpan. Periksa koneksi Anda dan coba lagi",
    "Sent you a request." to "Mengirim request untuk Anda.",
    "Accept Help" to "Terima Bantuan",
    "Chat with Helper" to "Chat dengan Helper",
    "Status" to "Status",
    "Open" to "Terbuka",
    "In progress" to "Dikerjakan",
    "Waiting for review" to "Menunggu verifikasi",
    "Done" to "Selesai",
    "Revise" to "Revisi",
    "Verify" to "Verifikasi",
    "Submit Answer" to "Kirim Jawaban",
    "Your answer" to "Jawaban Anda",
    "Explain your solution" to "Jelaskan solusi Anda",
    "Link (optional)" to "Tautan (opsional)",
    "Write your answer first" to "Tulis jawaban Anda dulu",
    "Answer sent. The student will verify it" to "Jawaban terkirim. Mahasiswa akan memverifikasinya",
    "Sent back to the helper for revision" to "Dikembalikan ke helper untuk direvisi",
    "You already accepted a helper for this request" to "Anda sudah menerima helper untuk request ini",
    "Ask for a revision" to "Minta revisi",
    "Tell the helper what to change." to "Beri tahu helper apa yang perlu diubah.",
    "Verify this answer?" to "Verifikasi jawaban ini?",
    "The request will be marked as done." to "Request akan ditandai selesai.",
    "Your revision note" to "Catatan revisi Anda",
    "Revision requested" to "Revisi diminta",
    "Send rating" to "Kirim rating",
    "Pick 1 to 5 stars" to "Pilih 1 sampai 5 bintang",
    "Thanks for rating your helper" to "Terima kasih sudah memberi rating",
    "Say something about their help (optional)" to "Ceritakan bantuan mereka (opsional)",
    "Verified!" to "Terverifikasi!",
    "To Do" to "Tugas",
    "Nothing to do yet" to "Belum ada tugas",
    "When a student accepts your help or sends you a request, it shows up here. Set your role to Mentor or Teacher in Profile to be listed as a helper." to "Saat mahasiswa menerima bantuan Anda atau mengirim request, tugasnya muncul di sini. Atur peran Anda ke Mentor atau Pengajar di Profil agar tampil sebagai helper.",
    "Reputation" to "Reputasi",
    "Questions Answered" to "Pertanyaan Dijawab",
    "Rating" to "Rating",
    "Total Earnings" to "Total Pendapatan",
    "Success Rate" to "Tingkat Keberhasilan",
    "Expertise" to "Keahlian",
    "Something went wrong. Check your connection and try again" to "Terjadi kesalahan. Periksa koneksi Anda dan coba lagi",
    "Couldn't load the latest data. Check your connection." to "Data terbaru gagal dimuat. Periksa koneksi Anda.",
    "Retry" to "Coba lagi"
)
