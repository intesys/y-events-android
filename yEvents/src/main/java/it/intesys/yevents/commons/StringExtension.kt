package it.intesys.yevents.commons


fun String.truncateAt(maxLength: Int): String {

    return if (this.length > maxLength) {
        this.substring(0, maxLength)
    } else {
        this
    }
}

fun String.useUnderscoreInsteadSpaces(): String {
    return this.replace(" ", "_")
}