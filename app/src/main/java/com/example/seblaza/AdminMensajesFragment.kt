package com.example.seblaza

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

// Sección independiente: bandeja de mensajes de Contáctanos con filtros
class AdminMensajesFragment : Fragment() {

    private enum class Filtro { TODOS, SIN_LEER, LEIDOS }

    private var mensajes: List<MensajeContacto> = emptyList()
    private var cargado = false
    private var filtro = Filtro.TODOS

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_mensajes, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<View>(R.id.chipTodos).setOnClickListener { cambiarFiltro(Filtro.TODOS) }
        view.findViewById<View>(R.id.chipSinLeer).setOnClickListener { cambiarFiltro(Filtro.SIN_LEER) }
        view.findViewById<View>(R.id.chipLeidos).setOnClickListener { cambiarFiltro(Filtro.LEIDOS) }
        if (cargado) pintar()
    }

    override fun onResume() {
        super.onResume()
        // Se recarga al volver del detalle para reflejar mensajes leídos o eliminados
        AdminDatos.cargarMensajes { resultado ->
            if (view == null) return@cargarMensajes
            resultado.onSuccess {
                mensajes = it
                cargado = true
                pintar()
                (activity as? MainActivity)?.actualizarContadorMensajes()
            }.onFailure {
                view?.findViewById<TextView>(R.id.txtVacioMensajes)?.text = "No se pudieron cargar los mensajes"
                Toast.makeText(requireContext(), "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cambiarFiltro(nuevo: Filtro) {
        filtro = nuevo
        pintar()
    }

    private fun pintar() {
        val v = view ?: return
        val sinLeer = mensajes.count { !it.leido }

        marcarChip(v.findViewById(R.id.chipTodos), "Todos ${mensajes.size}", filtro == Filtro.TODOS)
        marcarChip(v.findViewById(R.id.chipSinLeer), "Sin leer $sinLeer", filtro == Filtro.SIN_LEER)
        marcarChip(v.findViewById(R.id.chipLeidos), "Leídos ${mensajes.size - sinLeer}", filtro == Filtro.LEIDOS)

        val visibles = when (filtro) {
            Filtro.TODOS -> mensajes
            Filtro.SIN_LEER -> mensajes.filter { !it.leido }
            Filtro.LEIDOS -> mensajes.filter { it.leido }
        }

        val lista = v.findViewById<LinearLayout>(R.id.contListaMensajes)
        lista.removeAllViews()
        visibles.forEach { m ->
            lista.addView(AdminDatos.vistaMensaje(layoutInflater, lista, m) { abrirDetalle(it) })
        }

        val vacio = v.findViewById<TextView>(R.id.txtVacioMensajes)
        vacio.visibility = if (visibles.isEmpty()) View.VISIBLE else View.GONE
        vacio.text = when {
            mensajes.isEmpty() -> "Aún no hay mensajes"
            else -> "No hay mensajes en esta vista"
        }
    }

    private fun marcarChip(chip: TextView, texto: String, activo: Boolean) {
        chip.text = texto
        chip.setBackgroundResource(if (activo) R.drawable.bg_admin_chip_on else R.drawable.bg_admin_chip_off)
        chip.setTextColor(ContextCompat.getColor(chip.context, if (activo) R.color.white else R.color.login_etiqueta))
    }

    private fun abrirDetalle(m: MensajeContacto) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, AdminMensajeDetalleFragment.nuevo(m))
            .addToBackStack(null)
            .commit()
    }
}
