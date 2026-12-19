package com.example.data

data class BankInfo(
    val bin: String,
    val shortName: String,
    val code: String,
    val fullName: String,
    val logoUrl: String = "",
    val accentHex: Long = 0xFF334155L
)

object BankCatalog {
    private const val CDN = "https://cdn.vietqr.io/img"

    val banks: List<BankInfo> = listOf(
        BankInfo("970436", "Vietcombank", "VCB", "Ngân hàng TMCP Ngoại Thương Việt Nam", "$CDN/VCB.png", 0xFF334155L),
        BankInfo("970407", "Techcombank", "TCB", "Ngân hàng TMCP Kỹ Thương Việt Nam", "$CDN/TCB.png", 0xFF334155L),
        BankInfo("970422", "MBBank", "MB", "Ngân hàng TMCP Quân Đội", "$CDN/MB.png", 0xFF334155L),
        BankInfo("970418", "BIDV", "BIDV", "Ngân hàng TMCP Đầu Tư và Phát Triển VN", "$CDN/BIDV.png", 0xFF334155L),
        BankInfo("970415", "VietinBank", "ICB", "Ngân hàng TMCP Công Thương Việt Nam", "$CDN/ICB.png", 0xFF334155L),
        BankInfo("970416", "ACB", "ACB", "Ngân hàng TMCP Á Châu", "$CDN/ACB.png", 0xFF334155L),
        BankInfo("970432", "VPBank", "VPB", "Ngân hàng TMCP Việt Nam Thịnh Vượng", "$CDN/VPB.png", 0xFF334155L),
        BankInfo("970423", "TPBank", "TPB", "Ngân hàng TMCP Tiên Phong", "$CDN/TPB.png", 0xFF334155L),
        BankInfo("970403", "Sacombank", "STB", "Ngân hàng TMCP Sài Gòn Thương Tín", "$CDN/STB.png", 0xFF334155L),
        BankInfo("970405", "Agribank", "VBA", "Ngân hàng Nông Nghiệp & PTNT Việt Nam", "$CDN/VBA.png", 0xFF334155L),
        BankInfo("971025", "MoMo", "MOMO", "Công ty CP Dịch vụ Di động Trực Tuyến (Ví MoMo)", "$CDN/MOMO.png", 0xFF334155L),
        BankInfo("971005", "ViettelMoney", "VTLMONEY", "Tổng Công ty Dịch vụ số Viettel (Viettel Money)", "$CDN/VTLMONEY.png", 0xFF334155L),
        BankInfo("971011", "VNPTMoney", "VNPTMONEY", "Trung tâm Dịch vụ Tài chính số VNPT (VNPT Money)", "$CDN/VNPTMONEY.png", 0xFF334155L),
        BankInfo("970441", "VIB", "VIB", "Ngân hàng TMCP Quốc Tế Việt Nam", "$CDN/VIB.png", 0xFF334155L),
        BankInfo("970443", "SHB", "SHB", "Ngân hàng TMCP Sài Gòn - Hà Nội", "$CDN/SHB.png", 0xFF334155L),
        BankInfo("970437", "HDBank", "HDB", "Ngân hàng TMCP Phát Triển TP.HCM", "$CDN/HDB.png", 0xFF334155L),
        BankInfo("970448", "OCB", "OCB", "Ngân hàng TMCP Phương Đông", "$CDN/OCB.png", 0xFF334155L),
        BankInfo("970426", "MSB", "MSB", "Ngân hàng TMCP Hàng Hải Việt Nam", "$CDN/MSB.png", 0xFF334155L),
        BankInfo("970440", "SeABank", "SEAB", "Ngân hàng TMCP Đông Nam Á", "$CDN/SEAB.png", 0xFF334155L),
        BankInfo("970431", "Eximbank", "EIB", "Ngân hàng TMCP Xuất Nhập Khẩu VN", "$CDN/EIB.png", 0xFF334155L),
        BankInfo("970449", "LPBank", "LPB", "Ngân hàng TMCP Lộc Phát Việt Nam", "$CDN/LPB.png", 0xFF334155L),
        BankInfo("970428", "NamABank", "NAB", "Ngân hàng TMCP Nam Á", "$CDN/NAB.png", 0xFF334155L),
        BankInfo("546034", "CAKE", "CAKE", "Ngân hàng số CAKE by VPBank", "$CDN/CAKE.png", 0xFF334155L),
        BankInfo("963388", "Timo", "TIMO", "Ngân hàng số Timo by BVBank", "$CDN/TIMO.png", 0xFF334155L),
        BankInfo("970412", "PVcomBank", "PVCB", "Ngân hàng TMCP Đại Chúng Việt Nam", "$CDN/PVCB.png", 0xFF334155L),
        BankInfo("970409", "BacABank", "BAB", "Ngân hàng TMCP Bắc Á", "$CDN/BAB.png", 0xFF334155L),
        BankInfo("970454", "VietCapitalBank", "VCCB", "Ngân hàng TMCP Bản Việt (BVBank)", "$CDN/VCCB.png", 0xFF334155L),
        BankInfo("970406", "DongABank", "DOB", "Ngân hàng TMCP Đông Á", "$CDN/DOB.png", 0xFF334155L),
        BankInfo("970427", "VietABank", "VAB", "Ngân hàng TMCP Việt Á", "$CDN/VAB.png", 0xFF334155L),
        BankInfo("970429", "SCB", "SCB", "Ngân hàng TMCP Sài Gòn", "$CDN/SCB.png", 0xFF334155L),
        BankInfo("970424", "ShinhanBank", "SHBVN", "Ngân hàng TNHH MTV Shinhan Việt Nam", "$CDN/SHBVN.png", 0xFF334155L),
        BankInfo("970452", "KienLongBank", "KLB", "Ngân hàng TMCP Kiên Long", "$CDN/KLB.png", 0xFF334155L),
        BankInfo("970458", "UOB", "UOB", "Ngân hàng TNHH MTV United Overseas Bank VN", "$CDN/UOB.png", 0xFF334155L),
        BankInfo("422589", "CIMB", "CIMB", "Ngân hàng TNHH MTV CIMB Việt Nam", "$CDN/CIMB.png", 0xFF334155L)
    )

    fun findByBin(bin: String, source: List<BankInfo> = banks): BankInfo? =
        source.firstOrNull { it.bin == bin } ?: banks.firstOrNull { it.bin == bin }

    fun resolveLogoUrl(bin: String, explicitLogoUrl: String = "", source: List<BankInfo> = banks): String {
        if (explicitLogoUrl.isNotBlank()) return explicitLogoUrl
        return findByBin(bin, source)?.logoUrl.orEmpty()
    }

    fun search(query: String, source: List<BankInfo> = banks): List<BankInfo> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return source
        return source.filter { bank ->
            bank.shortName.lowercase().contains(trimmed) ||
                bank.code.lowercase().contains(trimmed) ||
                bank.fullName.lowercase().contains(trimmed) ||
                bank.bin.contains(trimmed)
        }
    }
}
