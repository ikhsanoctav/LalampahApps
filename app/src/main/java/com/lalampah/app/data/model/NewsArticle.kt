package com.lalampah.app.data.model

import androidx.annotation.DrawableRes
import com.lalampah.app.R

data class NewsArticle(
    val id: String,
    val tag: String,
    val category: String,
    val timeAgo: String,
    val title: String,
    val summary: String,
    val author: String = "DISHUB BANDUNG",
    val authorRole: String = "Admin Publikasi",
    @DrawableRes val imageRes: Int,
    val content: String,
    val relatedRouteCode: String? = null,
    val isImportant: Boolean = false
)

object NewsDummyData {
    val featuredNews = NewsArticle(
        id = "news-koridor-5-tmb",
        tag = "PENTING",
        category = "Rute",
        timeAgo = "1 Jam Lalu",
        title = "Penambahan Armada TMB Koridor 5 untuk Urai Kemacetan Sore",
        summary = "Langkah nyata MJT Kota Bandung untuk layanan transportasi yang semakin optimal dan nyaman.",
        author = "DISHUB BANDUNG",
        authorRole = "Admin Publikasi",
        imageRes = R.drawable.news_brt_koridor5,
        isImportant = true,
        relatedRouteCode = "TMB-05",
        content = """
            Dinas Perhubungan (Dishub) Kota Bandung bersama konsorsium pengelola Trans Metro Bandung (TMB) resmi menambah 10 unit armada bus berkapasitas besar untuk Koridor 5 (Stasiun Hall - Cibiru via Antapani).
            
            Langkah ini diambil menyusul peningkatan volume penumpang komuter pada jam pulang kerja sore hari yang melintasi koridor timur Bandung, khususnya ruas Jalan Jakarta, Antapani, dan Soekarno Hatta.
            
            Dengan penambahan armada ini, waktu tunggu (headway) antar bus yang sebelumnya mencapai 25 menit berhasil dipangkas menjadi 10 hingga 12 menit saja.
            
            Seluruh armada baru telah dilengkapi fasilitas modern seperti pendingin ruangan (AC), kamera pengawas CCTV, area khusus disabilitas, serta sistem pembayaran terintegrasi QRIS Lalampah.
        """.trimIndent()
    )

    private var _dynamicNewsList: List<NewsArticle>? = null

    val newsList: List<NewsArticle>
        get() = _dynamicNewsList ?: defaultNewsList

    fun updateFromBackend(articles: List<com.lalampah.app.data.api.models.NewsArticleDto>) {
        if (articles.isEmpty()) return
        _dynamicNewsList = articles.map { dto ->
            NewsArticle(
                id = "news-${dto.id}",
                tag = dto.category?.take(10) ?: "DISHUB",
                category = dto.category ?: "Info",
                timeAgo = "Hari ini",
                title = dto.title,
                summary = dto.summary ?: dto.content?.take(100) ?: "",
                author = dto.author ?: "DISHUB BANDUNG",
                authorRole = "Admin Publikasi",
                imageRes = R.drawable.news_brt_koridor5,
                content = dto.content ?: dto.summary ?: "",
                isImportant = dto.category?.contains("DARURAT", ignoreCase = true) == true
            )
        }
    }

    private val defaultNewsList: List<NewsArticle> = listOf(
        NewsArticle(
            id = "news-jadwal-cibiru-dago",
            tag = "RUTE",
            category = "Rute",
            timeAgo = "2 Jam Lalu",
            title = "Update Jadwal Terbaru Perjalanan MJT Cibiru – Dago",
            summary = "Perubahan jadwal dilakukan untuk mengoptimalkan konektivitas antarmoda...",
            author = "DISHUB BANDUNG",
            authorRole = "Admin Publikasi",
            imageRes = R.drawable.news_jadwal_brt,
            relatedRouteCode = "TMB-01",
            content = """
                Dinas Perhubungan (Dishub) Kota Bandung mengumumkan penyesuaian jadwal operasional layanan Mikro Trans Jakarta (MTJ) / Metro Transport Jabar untuk rute Cibiru - Dago. Langkah ini diambil guna meningkatkan keandalan layanan dan menyesuaikan dengan pola kepadatan lalu lintas terbaru di sepanjang koridor tersebut.

                Mulai awal pekan depan, akan terdapat penyesuaian interval keberangkatan sekitar 10-15 menit pada jam sibuk pagi dan sore hari guna mengakomodasi mobilitas pekerja dan pelajar secara lebih efisien.

                Jadwal operasional harian dimulai pukul 05:30 WIB dari Terminal Cibiru dan 06:00 WIB dari Terminal Dago, dengan jam operasional berakhir pada pukul 21:00 WIB.

                Armada yang dioperasikan merupakan bus listrik modern dengan tingkat emisi nol, kabin kedap suara, dan fasilitas USB charger di setiap kursi penumpang.

                Masyarakat diimbau untuk selalu memeriksa posisi real-time armada bus di aplikasi Lalampah sebelum bepergian agar terhindar dari waktu tunggu berlebih di halte.
            """.trimIndent()
        ),
        NewsArticle(
            id = "news-lalampah-berbagi",
            tag = "KOMUNITAS",
            category = "Komunitas",
            timeAgo = "6 Jam Lalu",
            title = "Lalampah Berbagi: Program Edukasi Transportasi Publik untuk Sekolah",
            summary = "Mengenalkan kemudahan bertransportasi umum sejak dini kepada generasi muda...",
            author = "KOMUNITAS LALAMPAH",
            authorRole = "Inisiator Komunitas",
            imageRes = R.drawable.news_edukasi_sekolah,
            content = """
                Program inisiatif Lalampah Berbagi menggelar rangkaian tur edukasi publik ke sekolah-sekolah di Kota Bandung. Kegiatan ini bertujuan memperkenalkan kemudahan, keamanan, dan etika bertransportasi massal kepada pelajar.

                Dalam sesi pelatihan interaktif, para siswa dibekali cara memanfaatkan aplikasi Lalampah untuk melihat rute transit, membaca perkiraan waktu kedatangan bus, serta mempraktikkan transaksi nontunai (cashless) secara tertib.

                Dukungan penuh dari Dishub Kota Bandung dan para relawan komunitas pecinta transportasi umum menjadikan acara ini disambut antusias oleh ratusan murid sekolah menengah.

                Gerakan ini diharapkan dapat membentuk kebiasaan bepergian ramah lingkungan serta mengurangi kepadatan kendaraan pribadi di sekitar kawasan sekolah.
            """.trimIndent()
        ),
        NewsArticle(
            id = "news-tarif-integrasi",
            tag = "TARIF",
            category = "Tarif",
            timeAgo = "1 Hari Lalu",
            title = "Pemberlakuan Tarif Integrasi Antara TMB dan Angkot Feeder Bandung Raya",
            summary = "Kini perjalanan jauh lebih hemat dengan sistem pembayaran satu pintu...",
            author = "DISHUB BANDUNG",
            authorRole = "Admin Publikasi",
            imageRes = R.drawable.news_tarif_integrasi,
            relatedRouteCode = "TMB-02",
            content = """
                Pemerintah Kota Bandung melalui Dishub secara resmi menerapkan tarif integrasi satu harga untuk layanan Trans Metro Bandung (TMB) dan armada feeder angkot modern.

                Dengan skema ini, pengguna cukup membayar satu kali sebesar Rp 5.000 untuk perjalanan multimoda dengan jendela waktu transit hingga 90 menit tanpa dikenakan biaya tarif baru saat berpindah armada.

                Sistem integrasi ini didukung penuh oleh teknologi tiket digital dan kode QRIS Lalampah yang memungkinkan validasi cepat dan otomatis di setiap halte transfer.

                Program ini diharapkan dapat menekan pengeluaran ongkos harian masyarakat sekaligus memacu kenaikan minat menggunakan transportasi umum di kawasan Bandung Raya.
            """.trimIndent()
        ),
        NewsArticle(
            id = "news-event-cfd-dago",
            tag = "EVENT",
            category = "Event",
            timeAgo = "2 Hari Lalu",
            title = "Shuttle Bus Ramah Lingkungan Siap Dukung Kelancaran CFD Dago",
            summary = "Dinas Perhubungan siapkan kantong parkir dan armada feeder gratis menuju arena CFD...",
            author = "DISHUB BANDUNG",
            authorRole = "Tim Manajemen Acara",
            imageRes = R.drawable.news_brt_koridor5,
            relatedRouteCode = "TMB-03",
            content = """
                Menyambut gelaran Car Free Day (CFD) Jalan Ir. H. Djuanda akhir pekan ini, Dishub Kota Bandung menyiapkan armada shuttle bus listrik untuk antar-jemput masyarakat dari titik parkir terdekat.

                Layanan shuttle beroperasi mulai pukul 05:30 sampai 10:30 WIB tanpa dipungut biaya. Warga cukup menunjukkan aplikasi Lalampah saat menaiki shuttle di kantong-kantong parkir resmi.

                Diharapkan fasilitas ini mempermudah warga menikmati ruang terbuka hijau tanpa mengkhawatirkan akses kendaraan atau parkir liar.
            """.trimIndent()
        )
    )

    fun getArticleById(id: String): NewsArticle {
        if (id == featuredNews.id) return featuredNews
        return newsList.find { it.id == id } ?: featuredNews
    }
}
