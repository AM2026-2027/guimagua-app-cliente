package pt.guimagua.cliente

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Ponto de entrada da app: inicializa o grafo de dependências do Hilt. */
@HiltAndroidApp
class GuimaguaClienteApp : Application()
