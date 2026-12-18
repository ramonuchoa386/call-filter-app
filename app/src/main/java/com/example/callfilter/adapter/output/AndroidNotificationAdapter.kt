package com.example.callfilter.adapter.output

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.callfilter.R
import com.example.callfilter.adapter.input.ui.MainActivity
import com.example.callfilter.domain.model.HOUR_MILLIS
import com.example.callfilter.domain.port.output.NotificationPort
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AndroidNotificationAdapter @Inject constructor(
    @ApplicationContext private val context: Context
) : NotificationPort {
    override fun mostrarChamadaBloqueada(quantidade: Int) {
        notificar(ID_BLOQUEIO, "$quantidade chamadas bloqueadas", EXTRA_HISTORICO, CANAL_BLOQUEIO)
    }

    override fun mostrarAvisoExpiracao(restanteMillis: Long) {
        val horas = restanteMillis / HOUR_MILLIS
        val minutos = (restanteMillis % HOUR_MILLIS) / 60_000
        notificar(ID_EXPIRACAO, "O bloqueio termina em ${horas}h${minutos.toString().padStart(2, '0')}", EXTRA_PRINCIPAL, CANAL_EXPIRACAO)
    }

    private fun notificar(id: Int, texto: String, destino: String, canal: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_DESTINO, destino)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentText(texto)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    companion object {
        const val CANAL_EXPIRACAO = "expiracao_bloqueio"
        const val CANAL_BLOQUEIO = "bloqueio_chamadas"
        const val ID_BLOQUEIO = 1001
        const val ID_EXPIRACAO = 1002
        const val EXTRA_DESTINO = "destino"
        const val EXTRA_HISTORICO = "historico"
        const val EXTRA_PRINCIPAL = "principal"
    }
}
