package com.example.data

import android.app.Application
import com.example.data.repository.PdflyRepository
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(application: Application) {
    val repository: PdflyRepository by lazy { PdflyRepository(application) }
}
