package com.example.seblaza

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Mensaje enviado desde la pantalla Contáctanos (colección "contactos")
data class MensajeContacto(
    val id: String,
    val nombre: String,
    val correo: String,
    val celular: String,
    val asunto: String,
    val texto: String,
    val fecha: Date?,
    val leido: Boolean
)

// Usuario registrado (colección "usuarios"); es administrador si rol == "admin"
data class UsuarioApp(
    val uid: String,
    val usuario: String,
    val correo: String,
    val esAdmin: Boolean
)

// Lectura de datos y utilidades compartidas por las pantallas de administración
object AdminDatos {

    private val localeEs: Locale = Locale.forLanguageTag("es-PE")

    // Pares (fondo pastel, color de las iniciales) que se reparten entre los avatares
    private val paleta = listOf(
        R.color.admin_pastel_petroleo to R.color.barra_petroleo,
        R.color.admin_pastel_azul to R.color.login_azul,
        R.color.admin_pastel_ambar to R.color.admin_ambar_texto,
        R.color.admin_pastel_coral to R.color.admin_coral_texto
    )

    fun cargarMensajes(alTerminar: (Result<List<MensajeContacto>>) -> Unit) {
        FirebaseFirestore.getInstance().collection("contactos").get()
            .addOnSuccessListener { resultado ->
                // Se ordena aquí porque los mensajes antiguos no tienen el campo "fecha"
                val lista = resultado.documents
                    .map { aMensaje(it) }
                    .sortedByDescending { it.fecha?.time ?: 0L }
                alTerminar(Result.success(lista))
            }
            .addOnFailureListener { alTerminar(Result.failure(it)) }
    }

    fun cargarUsuarios(alTerminar: (Result<List<UsuarioApp>>) -> Unit) {
        FirebaseFirestore.getInstance().collection("usuarios").get()
            .addOnSuccessListener { resultado ->
                val lista = resultado.documents
                    .map { aUsuario(it) }
                    .sortedWith(compareByDescending<UsuarioApp> { it.esAdmin }.thenBy { it.usuario.lowercase() })
                alTerminar(Result.success(lista))
            }
            .addOnFailureListener { alTerminar(Result.failure(it)) }
    }

    private fun aMensaje(doc: DocumentSnapshot) = MensajeContacto(
        id = doc.id,
        nombre = doc.getString("nombreCompleto").orEmpty(),
        correo = doc.getString("correo").orEmpty(),
        celular = doc.getString("celular").orEmpty(),
        asunto = doc.getString("asunto").orEmpty(),
        texto = doc.getString("mensaje").orEmpty(),
        fecha = doc.getTimestamp("fecha")?.toDate(),
        leido = doc.getBoolean("leido") ?: false
    )

    private fun aUsuario(doc: DocumentSnapshot): UsuarioApp {
        val correo = doc.getString("correo").orEmpty()
        val nombre = doc.getString("usuario")?.takeIf { it.isNotBlank() } ?: correo.substringBefore("@")
        return UsuarioApp(doc.id, nombre, correo, doc.getString("rol") == "admin")
    }

    fun iniciales(nombre: String): String {
        val partes = nombre.trim().split(" ").filter { it.isNotEmpty() }
        return when {
            partes.isEmpty() -> "?"
            partes.size == 1 -> partes[0].take(2).uppercase()
            else -> (partes[0].take(1) + partes[1].take(1)).uppercase()
        }
    }

    fun pintarAvatar(vista: TextView, nombre: String, indice: Int) {
        val (fondo, tinta) = paleta[indice % paleta.size]
        vista.text = iniciales(nombre)
        vista.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(vista.context, fondo))
        vista.setTextColor(ContextCompat.getColor(vista.context, tinta))
    }

    // "Hoy 10:42", "Ayer" o "09 dic"
    fun fechaCorta(fecha: Date?): String {
        if (fecha == null) return "Sin fecha"
        val ahora = Calendar.getInstance()
        val c = Calendar.getInstance().apply { time = fecha }
        val mismoAnio = ahora.get(Calendar.YEAR) == c.get(Calendar.YEAR)
        val dif = ahora.get(Calendar.DAY_OF_YEAR) - c.get(Calendar.DAY_OF_YEAR)
        return when {
            mismoAnio && dif == 0 -> "Hoy " + SimpleDateFormat("HH:mm", localeEs).format(fecha)
            mismoAnio && dif == 1 -> "Ayer"
            else -> SimpleDateFormat("dd MMM", localeEs).format(fecha).replace(".", "")
        }
    }

    fun fechaLarga(fecha: Date?): String {
        if (fecha == null) return "Sin fecha de recepción"
        val hora = SimpleDateFormat("HH:mm", localeEs).format(fecha)
        val ahora = Calendar.getInstance()
        val c = Calendar.getInstance().apply { time = fecha }
        val hoy = ahora.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
            ahora.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)
        return if (hoy) "Recibido hoy a las $hora"
        else "Recibido el " + SimpleDateFormat("dd/MM/yyyy", localeEs).format(fecha) + " a las $hora"
    }

    // Fila de la lista de mensajes
    fun vistaMensaje(
        inflater: LayoutInflater,
        contenedor: ViewGroup,
        m: MensajeContacto,
        alTocar: (MensajeContacto) -> Unit
    ): View {
        val v = inflater.inflate(R.layout.item_admin_mensaje, contenedor, false)
        val nombre = v.findViewById<TextView>(R.id.txtMsgNombre)
        nombre.text = m.nombre.ifBlank { "Sin nombre" }
        nombre.setTypeface(null, if (m.leido) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
        v.findViewById<TextView>(R.id.txtMsgHora).text = fechaCorta(m.fecha)
        v.findViewById<TextView>(R.id.txtMsgAsunto).text = m.asunto.ifBlank { "(sin asunto)" }
        v.findViewById<TextView>(R.id.txtMsgSnippet).text = m.texto.replace("\n", " ")
        v.findViewById<View>(R.id.viewPunto).visibility = if (m.leido) View.INVISIBLE else View.VISIBLE
        v.setOnClickListener { alTocar(m) }
        return v
    }

    // Fila de la lista de usuarios
    fun vistaUsuario(
        inflater: LayoutInflater,
        contenedor: ViewGroup,
        u: UsuarioApp,
        indice: Int,
        alTocar: ((UsuarioApp) -> Unit)?
    ): View {
        val v = inflater.inflate(R.layout.item_admin_usuario, contenedor, false)
        pintarAvatar(v.findViewById(R.id.txtUsrIniciales), u.usuario, indice)
        v.findViewById<TextView>(R.id.txtUsrNombre).text = u.usuario
        v.findViewById<TextView>(R.id.txtUsrCorreo).text = u.correo
        val rol = v.findViewById<TextView>(R.id.txtUsrRol)
        if (u.esAdmin) {
            rol.text = "Admin"
            rol.setBackgroundResource(R.drawable.bg_admin_rol_admin)
            rol.setTextColor(ContextCompat.getColor(v.context, R.color.white))
        } else {
            rol.text = "Usuario"
            rol.setBackgroundResource(R.drawable.bg_admin_rol_usuario)
            rol.setTextColor(ContextCompat.getColor(v.context, R.color.login_texto))
        }
        if (alTocar != null) v.setOnClickListener { alTocar(u) } else v.isClickable = false
        return v
    }
}
