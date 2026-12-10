package com.frankensosege.frankentools.data.model

data class OpenSourceLicense(
    val name: String,
    val version: String,
    val licenseType: String,
    val notice: String,
)

object OpenSourceLicenses {

    private const val APACHE_URL = "https://www.apache.org/licenses/LICENSE-2.0"

    private fun apacheNotice(copyright: String): String =
        "$copyright\n\nLicensed under the Apache License, Version 2.0. " +
                "You may obtain a copy of the License at $APACHE_URL\n\n" +
                "Unless required by applicable law or agreed to in writing, software distributed under " +
                "the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF " +
                "ANY KIND, either express or implied."

    val items: List<OpenSourceLicense> = listOf(
        OpenSourceLicense(
            name = "Jetpack Compose",
            version = "BOM 2025.10.00",
            licenseType = "Apache License 2.0",
            notice = apacheNotice("Copyright The Android Open Source Project"),
        ),
        OpenSourceLicense(
            name = "AndroidX Lifecycle / Activity / Navigation / Fragment",
            version = "2.9.4 / 1.11.0 / 2.9.5 / 1.8.9",
            licenseType = "Apache License 2.0",
            notice = apacheNotice("Copyright The Android Open Source Project"),
        ),
        OpenSourceLicense(
            name = "AndroidX Room",
            version = "2.8.2",
            licenseType = "Apache License 2.0",
            notice = apacheNotice("Copyright The Android Open Source Project"),
        ),
        OpenSourceLicense(
            name = "AndroidX DataStore",
            version = "1.1.7",
            licenseType = "Apache License 2.0",
            notice = apacheNotice("Copyright The Android Open Source Project"),
        ),
        OpenSourceLicense(
            name = "Kotlin / Kotlin Coroutines",
            version = "2.2.20 / 1.10.2",
            licenseType = "Apache License 2.0",
            notice = apacheNotice("Copyright JetBrains s.r.o. and Kotlin Programming Language contributors"),
        ),
        OpenSourceLicense(
            name = "ARCore SDK",
            version = "1.50.0",
            licenseType = "Apache License 2.0 (SDK)",
            notice = apacheNotice("Copyright Google LLC") +
                    "\n\nThis application runs on Google Play Services for AR (ARCore), " +
                    "which is provided by Google LLC and governed by the Google Privacy Policy.",
        ),
        OpenSourceLicense(
            name = "Google Mobile Ads SDK (AdMob)",
            version = "24.7.0",
            licenseType = "Google AdMob terms and policies",
            notice = "The Google Mobile Ads SDK is provided by Google LLC and is subject to " +
                    "the Google AdMob Terms and Conditions and AdMob policies.",
        ),
        OpenSourceLicense(
            name = "Google Play In-App Update",
            version = "2.1.0",
            licenseType = "Android Software Development Kit License",
            notice = "Google Play libraries are provided by Google LLC and are subject to " +
                    "the Android Software Development Kit License Agreement.",
        ),
    )
}