package pt.guimagua.cliente.domain.client

/** Regras puras sobre o nome do cliente. */
object ClientNames {

    /**
     * Iniciais para o avatar: primeira letra do primeiro e do último nome.
     * Ignora abreviaturas de títulos ("Dr.", "Eng.") para "Dr. Manuel Antunes" dar "MA".
     */
    fun initials(name: String): String {
        val words = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() && !it.endsWith(".") && it.first().isLetter() }
        return when (words.size) {
            0 -> ""
            1 -> words.first().take(1).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }
}
