package com.example.seblaza

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

// Sección independiente: usuarios registrados, búsqueda y cambio de rol
class AdminUsuariosFragment : Fragment() {

    private var usuarios: List<UsuarioApp> = emptyList()
    private var cargado = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_usuarios, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<EditText>(R.id.edtBuscarUsuario).doAfterTextChanged { pintar() }
        if (cargado) pintar()
    }

    override fun onResume() {
        super.onResume()
        cargar()
    }

    private fun cargar() {
        AdminDatos.cargarUsuarios { resultado ->
            if (view == null) return@cargarUsuarios
            resultado.onSuccess {
                usuarios = it
                cargado = true
                pintar()
            }.onFailure {
                view?.findViewById<TextView>(R.id.txtCantidadUsuarios)?.text = "No se pudieron cargar los usuarios"
                Toast.makeText(requireContext(), "Error: ${it.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun pintar() {
        val v = view ?: return
        val consulta = v.findViewById<EditText>(R.id.edtBuscarUsuario).text.toString().trim().lowercase()
        val visibles = if (consulta.isEmpty()) usuarios else usuarios.filter {
            it.usuario.lowercase().contains(consulta) || it.correo.lowercase().contains(consulta)
        }

        v.findViewById<TextView>(R.id.txtCantidadUsuarios).text = when {
            consulta.isNotEmpty() -> "${visibles.size} de ${usuarios.size} usuarios"
            usuarios.size == 1 -> "1 usuario registrado"
            else -> "${usuarios.size} usuarios registrados"
        }

        val lista = v.findViewById<LinearLayout>(R.id.contListaUsuarios)
        lista.removeAllViews()
        visibles.forEachIndexed { i, u ->
            lista.addView(AdminDatos.vistaUsuario(layoutInflater, lista, u, i) { cambiarRol(it) })
        }
    }

    private fun cambiarRol(u: UsuarioApp) {
        val esYo = FirebaseAuth.getInstance().currentUser?.uid == u.uid
        if (esYo && u.esAdmin) {
            Toast.makeText(context, "No puedes quitarte tu propio rol de administrador", Toast.LENGTH_SHORT).show()
            return
        }
        val hacerAdmin = !u.esAdmin
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (hacerAdmin) "Dar acceso de administrador" else "Quitar acceso de administrador")
            .setMessage(
                if (hacerAdmin) "${u.usuario} podrá ver los mensajes y los usuarios de la aplicación."
                else "${u.usuario} dejará de ver la sección de administración."
            )
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar") { _, _ ->
                FirebaseFirestore.getInstance().collection("usuarios").document(u.uid)
                    .update("rol", if (hacerAdmin) "admin" else "usuario")
                    .addOnSuccessListener {
                        Toast.makeText(context, "Rol actualizado", Toast.LENGTH_SHORT).show()
                        cargar()
                    }
                    .addOnFailureListener {
                        Toast.makeText(context, "No se pudo actualizar: ${it.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .show()
    }
}
