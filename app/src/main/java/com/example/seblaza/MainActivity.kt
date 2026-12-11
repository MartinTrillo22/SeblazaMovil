package com.example.seblaza

import android.content.Intent
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var toolbar: MaterialToolbar
    private lateinit var navView: NavigationView
    private lateinit var toggle: ActionBarDrawerToggle
    var isLoggedIn: Boolean = false

    // true solo si en Firestore usuarios/{uid}.rol == "admin"; controla la sección Administración
    var esAdmin: Boolean = false
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        toolbar = findViewById(R.id.toolbar)

        setSupportActionBar(toolbar)

        // Configurar el ícono del menú (hamburguesa) en la barra superior
        toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar, R.string.open_nav, R.string.close_nav
        )
        toggle.drawerArrowDrawable.color = ContextCompat.getColor(this, R.color.white)
        toggle.setHomeAsUpIndicator(ContextCompat.getDrawable(this, R.drawable.ic_flecha_atras))
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // Escuchar los clics en el menú
        navView.setNavigationItemSelectedListener(this)

        // Firebase Auth guarda la sesión en el dispositivo hasta que se llama a signOut()
        isLoggedIn = FirebaseAuth.getInstance().currentUser != null
        setDrawerEnabled(isLoggedIn)

        // Con sesión activa se entra directo a Inicio; sin sesión, al Login sin menú
        if (savedInstanceState == null) {
            if (isLoggedIn) {
                ingresarAlAplicativo()
            } else {
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, LoginFragment())
                    .commit()
            }
        }

        // Manejo del botón atrás para evitar regresar al Login una vez autenticado
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    // Si está en Inicio o en Login sin nada en la pila, cierra la aplicación
                    finish()
                }
            }
        })
    }

    // Activar u ocultar la barra superior y el menú lateral según el estado de sesión
    fun setDrawerEnabled(enabled: Boolean) {
        if (enabled) {
            drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            toolbar.visibility = View.VISIBLE
        } else {
            drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            toolbar.visibility = View.GONE
        }
    }

    // Método llamado cuando el usuario inicia sesión exitosamente
    fun ingresarAlAplicativo() {
        isLoggedIn = true
        setDrawerEnabled(true)

        // Limpia toda la pila de navegación para que al presionar "Atrás" no vuelva al Login
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, InicioFragment())
            .commit()

        navView.setCheckedItem(R.id.nav_inicio)

        mostrarUsuarioEnBarra()
    }

    // Muestra "SEBLAZA" y, al lado, el nombre de usuario guardado en Firestore al registrarse
    private fun mostrarUsuarioEnBarra() {
        val usuarioActual = FirebaseAuth.getInstance().currentUser
        val respaldo = usuarioActual?.email?.substringBefore("@")
        establecerTituloBarra(null)
        // Hasta confirmar el rol en Firestore, la sección Administración permanece oculta
        aplicarRol(false)

        val uid = usuarioActual?.uid ?: return
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).get()
            .addOnSuccessListener { doc ->
                establecerTituloBarra(doc.getString("usuario") ?: respaldo)
                // Evita aplicar el rol si la sesión cambió mientras se consultaba
                if (FirebaseAuth.getInstance().currentUser?.uid == uid) {
                    aplicarRol(doc.getString("rol") == "admin")
                }
            }
            .addOnFailureListener { establecerTituloBarra(respaldo) }
    }

    // Muestra u oculta el grupo "Administración" del menú lateral
    private fun aplicarRol(admin: Boolean) {
        esAdmin = admin
        navView.menu.findItem(R.id.seccion_admin)?.isVisible = admin
        if (admin) actualizarContadorMensajes()
    }

    // Cantidad de mensajes sin leer junto a la opción "Mensajes"
    fun actualizarContadorMensajes() {
        if (!esAdmin) return
        AdminDatos.cargarMensajes { resultado ->
            val sinLeer = resultado.getOrNull()?.count { !it.leido } ?: return@cargarMensajes
            val badge = navView.menu.findItem(R.id.nav_admin_mensajes)?.actionView as? TextView
                ?: return@cargarMensajes
            badge.text = sinLeer.toString()
            badge.visibility = if (sinLeer > 0) View.VISIBLE else View.GONE
        }
    }

    // Reemplaza el contenido y limpia la pila para que "Atrás" no vuelva a pantallas viejas
    private fun mostrarFragment(fragment: Fragment) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    private fun fragmentAdmin(itemId: Int): Fragment = when (itemId) {
        R.id.nav_admin_mensajes -> AdminMensajesFragment()
        R.id.nav_admin_usuarios -> AdminUsuariosFragment()
        else -> AdminResumenFragment()
    }

    // Lo usan los botones "Ver todos" del Resumen
    fun abrirSeccionAdmin(itemId: Int) {
        if (!esAdmin) return
        navView.setCheckedItem(itemId)
        mostrarFragment(fragmentAdmin(itemId))
    }

    // Cambia el botón de la barra: hamburguesa normal o flecha de regreso (pantalla de detalle)
    fun mostrarFlechaAtras(mostrar: Boolean) {
        toggle.isDrawerIndicatorEnabled = !mostrar
        if (mostrar) {
            toggle.setToolbarNavigationClickListener { onBackPressedDispatcher.onBackPressed() }
        }
    }

    private fun establecerTituloBarra(nombre: String?) {
        val marca = "SEBLAZA"
        if (nombre.isNullOrBlank()) {
            supportActionBar?.title = marca
            return
        }
        val texto = SpannableString("$marca  $nombre")
        val inicio = marca.length + 2
        texto.setSpan(RelativeSizeSpan(0.7f), inicio, texto.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        texto.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color.barra_nombre)),
            inicio, texto.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        supportActionBar?.title = texto
    }

    // Lógica para cambiar de Fragment según la opción seleccionada
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_inicio -> mostrarFragment(InicioFragment())
            R.id.nav_nosotros -> mostrarFragment(NosotrosFragment())
            R.id.nav_contactos -> mostrarFragment(ContactosFragment())
            R.id.nav_admin_resumen, R.id.nav_admin_mensajes, R.id.nav_admin_usuarios -> {
                if (esAdmin) {
                    mostrarFragment(fragmentAdmin(item.itemId))
                } else {
                    Toast.makeText(this, "Acceso solo para administradores", Toast.LENGTH_SHORT).show()
                    drawerLayout.closeDrawer(GravityCompat.START)
                    return false
                }
            }
            R.id.nav_salario -> {
                val intent = Intent(this, SalarioActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_login -> {
                // Cerrar sesión en Firebase Auth y restaurar estado inicial de la app
                FirebaseAuth.getInstance().signOut()
                isLoggedIn = false
                aplicarRol(false)
                setDrawerEnabled(false)
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, LoginFragment()).commit()
                Toast.makeText(this, "Sesión cerrada exitosamente", Toast.LENGTH_SHORT).show()
            }
        }
        // Cerrar el menú después de hacer clic
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    // Lógica para que el botón de hamburguesa reaccione al toque
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}