package com.example.seblaza

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date

// Detalle de un mensaje: responder por correo, marcar como leído o eliminar
class AdminMensajeDetalleFragment : Fragment() {

    private lateinit var mensajeId: String
    private lateinit var nombre: String
    private lateinit var correo: String
    private lateinit var celular: String
    private lateinit var asunto: String
    private lateinit var texto: String
    private var fecha: Date? = null
    private var leido = false

    companion object {
        fun nuevo(m: MensajeContacto) = AdminMensajeDetalleFragment().apply {
            arguments = Bundle().apply {
                putString("id", m.id)
                putString("nombre", m.nombre)
                putString("correo", m.correo)
                putString("celular", m.celular)
                putString("asunto", m.asunto)
                putString("texto", m.texto)
                putLong("fecha", m.fecha?.time ?: -1L)
                putBoolean("leido", m.leido)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val a = requireArguments()
        mensajeId = a.getString("id").orEmpty()
        nombre = a.getString("nombre").orEmpty()
        correo = a.getString("correo").orEmpty()
        celular = a.getString("celular").orEmpty()
        asunto = a.getString("asunto").orEmpty()
        texto = a.getString("texto").orEmpty()
        fecha = a.getLong("fecha", -1L).takeIf { it >= 0 }?.let { Date(it) }
        leido = savedInstanceState?.getBoolean("leido") ?: a.getBoolean("leido")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("leido", leido)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? = inflater.inflate(R.layout.fragment_admin_mensaje_detalle, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.txtFechaMensaje).text = AdminDatos.fechaLarga(fecha)
        AdminDatos.pintarAvatar(view.findViewById(R.id.txtDetIniciales), nombre, 0)
        view.findViewById<TextView>(R.id.txtDetNombre).text = nombre.ifBlank { "Sin nombre" }
        view.findViewById<TextView>(R.id.txtDetCorreo).text = correo.ifBlank { "—" }
        view.findViewById<TextView>(R.id.txtDetCelular).text = celular.ifBlank { "—" }
        view.findViewById<TextView>(R.id.txtDetAsunto).text = asunto.ifBlank { "(sin asunto)" }
        view.findViewById<TextView>(R.id.txtDetTexto).text = texto
        mostrarEstado(view)

        view.findViewById<Button>(R.id.btnResponder).setOnClickListener { responder() }
        view.findViewById<Button>(R.id.btnMarcarLeido).setOnClickListener { cambiarLeido(!leido) }
        view.findViewById<Button>(R.id.btnEliminar).setOnClickListener { confirmarEliminar() }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.mostrarFlechaAtras(true)
    }

    override fun onDestroyView() {
        (activity as? MainActivity)?.mostrarFlechaAtras(false)
        super.onDestroyView()
    }

    private fun mostrarEstado(v: View) {
        val estado = v.findViewById<TextView>(R.id.txtDetEstado)
        val boton = v.findViewById<Button>(R.id.btnMarcarLeido)
        val ctx = v.context
        if (leido) {
            estado.text = "LEÍDO"
            estado.backgroundTintList = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.admin_pastel_petroleo)
            )
            estado.setTextColor(ContextCompat.getColor(ctx, R.color.barra_petroleo))
            boton.text = "Marcar como no leído"
        } else {
            estado.text = "SIN LEER"
            estado.backgroundTintList = android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(ctx, R.color.admin_pastel_coral)
            )
            estado.setTextColor(ContextCompat.getColor(ctx, R.color.admin_coral_texto))
            boton.text = "Marcar como leído"
        }
    }

    private fun cambiarLeido(nuevo: Boolean) {
        FirebaseFirestore.getInstance().collection("contactos").document(mensajeId)
            .update("leido", nuevo)
            .addOnSuccessListener {
                leido = nuevo
                view?.let { mostrarEstado(it) }
                (activity as? MainActivity)?.actualizarContadorMensajes()
            }
            .addOnFailureListener {
                Toast.makeText(context, "No se pudo actualizar: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun confirmarEliminar() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Eliminar mensaje")
            .setMessage("Se eliminará el mensaje de ${nombre.ifBlank { "este contacto" }}. Esta acción no se puede deshacer.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Eliminar") { _, _ -> eliminar() }
            .show()
    }

    private fun eliminar() {
        FirebaseFirestore.getInstance().collection("contactos").document(mensajeId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(context, "Mensaje eliminado", Toast.LENGTH_SHORT).show()
                (activity as? MainActivity)?.actualizarContadorMensajes()
                if (isAdded) parentFragmentManager.popBackStack()
            }
            .addOnFailureListener {
                Toast.makeText(context, "No se pudo eliminar: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun responder() {
        if (correo.isBlank()) {
            Toast.makeText(context, "Este mensaje no tiene correo", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(correo))
            putExtra(Intent.EXTRA_SUBJECT, "Re: ${asunto.ifBlank { "Tu consulta a SEBLAZA" }}")
        }
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No hay una aplicación de correo instalada", Toast.LENGTH_SHORT).show()
        }
    }
}
