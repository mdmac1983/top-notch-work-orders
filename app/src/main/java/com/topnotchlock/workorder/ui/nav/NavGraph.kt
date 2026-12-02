package com.topnotchlock.workorder.ui.nav

import android.net.Uri

object Routes {
    // Top-level tabs (deadbolt navigation)
    const val NEW_WORK_ORDER = "new_work_order"
    const val HISTORY = "history"
    const val VENDORS = "vendors"
    const val SETTINGS = "settings"

    // Pushed screens
    const val REVIEW = "review"
    const val VENDOR_EDIT = "vendor_edit/{vendorId}"
    const val PDF_VIEW = "pdf_view/{path}"
    const val COMPANY_EDIT = "company_edit/{companyId}"

    /** Company id used for "add a new profile". */
    const val NEW_COMPANY = "__new__"

    val TOP_LEVEL = listOf(NEW_WORK_ORDER, HISTORY, VENDORS, SETTINGS)

    fun vendorEdit(vendorId: String) = "vendor_edit/${Uri.encode(vendorId)}"

    /** [path] is the absolute file path on disk; URL-encoded since it contains "/". */
    fun pdfView(path: String) = "pdf_view/${Uri.encode(path)}"

    fun companyEdit(companyId: String) = "company_edit/${Uri.encode(companyId)}"
}
