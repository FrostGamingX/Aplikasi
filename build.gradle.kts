// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    id("com.google.gms.google-services") version "4.4.4" apply false

}
// Tambahkan ini jika belum ada
tasks.named<Wrapper>("wrapper") {
    gradleVersion = "8.7"  // atau 8.6, versi stabil
}
