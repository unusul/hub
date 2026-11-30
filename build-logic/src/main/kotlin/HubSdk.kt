import org.gradle.api.JavaVersion

/** SDK levels and Java target shared by every module of the hub. */
object HubSdk {
    const val COMPILE = 35
    const val TARGET = 35
    const val MIN = 30 // Android 11
    val JAVA = JavaVersion.VERSION_17
}
