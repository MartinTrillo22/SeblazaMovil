package com.example.seblaza

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment

// Sección independiente: cifras generales, último mensaje y usuarios recientes
class AdminResumenFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_resumen, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val main = activity as? MainActivity
        view.findViewById<View>(R.id.btnVerMensajes).setOnClickListener {
            main?.abrirSeccionAdmin(R.id.nav_admin_mensajes)
        }
        view.findViewById<View>(R.id.btnVerUsuarios).setOnClickListener {
            main?.abrirSeccionAdmin(R.id.nav_admin_usuarios)
        }
    }

    override fun onResume() {
        super.onResume()
        cargarMensajes()
        cargarUsuarios()
    }

    private fun cargarMensajes() {
        AdminDatos.cargarMensajes { resultado ->
            val v = view ?: return@cargarMensajes
            resultado.onSuccess { lista ->
                v.findViewById<TextView>(R.id.txtTotalMensajes).text = lista.size.toString()
                v.findViewById<TextView>(R.id.txtSinLeer).text = lista.count { !it.leido }.toString()

                val cont = v.findViewById<LinearLayout>(R.id.contUltimoMensaje)
                cont.removeAllViews()
                val ultimo = lista.firstOrNull()
                if (ultimo == null) {
                    cont.addView(textoVacio("Aún no hay mensajes"))
                } else {
                    cont.addView(
                        AdminDatos.vistaMensaje(layoutInflater, cont, ultimo) {
                            (activity as? MainActivity)?.abrirSeccionAdmin(R.id.nav_admin_mensajes)
                        }
                    )
                }
            }.onFailure {
                Toast.makeText(requireContext(), "No se pudieron cargar los mensajes", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cargarUsuarios() {
        AdminDatos.cargarUsuarios { resultado ->
            val v = view ?: return@cargarUsuarios
            resultado.onSuccess { lista ->
                v.findViewById<TextView>(R.id.txtTotalUsuarios).text = lista.size.toString()
                v.findViewById<TextView>(R.id.txtTotalAdmins).text = lista.count { it.esAdmin }.toString()

                val cont = v.findViewById<LinearLayout>(R.id.contUsuariosRecientes)
                cont.removeAllViews()
                if (lista.isEmpty()) {
                    cont.addView(textoVacio("Aún no hay usuarios"))
                } else {
                    lista.take(2).forEachIndexed { i, u ->
                        cont.addView(AdminDatos.vistaUsuario(layoutInflater, cont, u, i, null))
                    }
                }
            }.onFailure {
                Toast.makeText(requireContext(), "No se pudieron cargar los usuarios", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun textoVacio(texto: String) = TextView(requireContext()).apply {
        text = texto
        textSize = 14f
        setTextColor(requireContext().getColor(R.color.login_texto))
    }
}
