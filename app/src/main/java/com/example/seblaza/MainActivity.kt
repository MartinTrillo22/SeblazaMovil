package com.example.seblaza

import android.content.Intent
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.FragmentManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.navigation.NavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var toolbar: MaterialToolbar
    var isLoggedIn: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawer_layout)
        val navView = findViewById<NavigationView>(R.id.nav_view)
        toolbar = findViewById(R.id.toolbar)

        setSupportActionBar(toolbar)

        // Configurar el ícono del menú (hamburguesa) en la barra superior
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar, R.string.open_nav, R.string.close_nav
        )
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

        val navView = findViewById<NavigationView>(R.id.nav_view)
        navView.setCheckedItem(R.id.nav_inicio)

        mostrarUsuarioEnBarra()
    }

    // Muestra "SEBLAZA" y, al lado, el nombre de usuario guardado en Firestore al registrarse
    private fun mostrarUsuarioEnBarra() {
        val usuarioActual = FirebaseAuth.getInstance().currentUser
        val respaldo = usuarioActual?.email?.substringBefore("@")
        establecerTituloBarra(null)

        val uid = usuarioActual?.uid ?: return
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).get()
            .addOnSuccessListener { doc -> establecerTituloBarra(doc.getString("usuario") ?: respaldo) }
            .addOnFailureListener { establecerTituloBarra(respaldo) }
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
            R.id.nav_inicio -> supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, InicioFragment()).commit()
            R.id.nav_nosotros -> supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, NosotrosFragment()).commit()
            R.id.nav_contactos -> supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, ContactosFragment()).commit()
            R.id.nav_salario -> {
                val intent = Intent(this, SalarioActivity::class.java)
                startActivity(intent)
            }
            R.id.nav_login -> {
                // Cerrar sesión en Firebase Auth y restaurar estado inicial de la app
                FirebaseAuth.getInstance().signOut()
                isLoggedIn = false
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