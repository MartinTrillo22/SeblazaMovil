package com.example.seblaza

import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth

class LoginFragment : Fragment() {

    private lateinit var usuario: EditText
    private lateinit var contrasena: EditText
    private lateinit var btnToggleContrasena: ImageView
    private lateinit var ingresar: Button
    private lateinit var registrar: Button
    private lateinit var auth: FirebaseAuth
    private var isPasswordVisible: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_login, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        auth = FirebaseAuth.getInstance()
        initViews(view)
        setupListeners()
    }

    private fun initViews(view: View) {
        usuario = view.findViewById(R.id.editTextUsuario)
        contrasena = view.findViewById(R.id.editTextContrasena)
        btnToggleContrasena = view.findViewById(R.id.btnToggleContrasena)
        ingresar = view.findViewById(R.id.btnIngresar)
        registrar = view.findViewById(R.id.btnIrARegistrar)
    }

    private fun setupListeners() {
        ingresar.setOnClickListener {
            iniciarSesionFirebase()
        }

        registrar.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, RegistroFragment())
                .addToBackStack(null)
                .commit()
        }

        btnToggleContrasena.setOnClickListener {
            togglePasswordVisibility()
        }
    }

    private fun iniciarSesionFirebase() {
        val emailText = usuario.text.toString().trim()
        val passText = contrasena.text.toString().trim()

        if (emailText.isEmpty()) {
            usuario.error = "Por favor, ingrese su correo electrónico"
            usuario.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
            usuario.error = "Por favor, ingrese un correo válido"
            usuario.requestFocus()
            return
        }

        if (passText.isEmpty()) {
            contrasena.error = "Por favor, ingrese su contraseña"
            contrasena.requestFocus()
            return
        }

        ingresar.isEnabled = false

        auth.signInWithEmailAndPassword(emailText, passText)
            .addOnCompleteListener { task ->
                ingresar.isEnabled = true
                if (task.isSuccessful) {
                    navegarAInicio()
                } else {
                    Toast.makeText(
                        requireContext(),
                        "Error al iniciar sesión: ${task.exception?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun togglePasswordVisibility() {
        if (isPasswordVisible) {
            contrasena.transformationMethod = PasswordTransformationMethod.getInstance()
            btnToggleContrasena.setImageResource(R.drawable.ic_eye_off)
            isPasswordVisible = false
        } else {
            contrasena.transformationMethod = HideReturnsTransformationMethod.getInstance()
            btnToggleContrasena.setImageResource(R.drawable.ic_eye)
            isPasswordVisible = true
        }
        contrasena.setSelection(contrasena.text.length)
    }

    private fun navegarAInicio() {
        Toast.makeText(requireContext(), "¡Inicio de sesión exitoso!", Toast.LENGTH_SHORT).show()
        limpiarTextos()
        (activity as? MainActivity)?.ingresarAlAplicativo()
    }

    private fun limpiarTextos() {
        usuario.text.clear()
        contrasena.text.clear()
        usuario.error = null
        contrasena.error = null
        if (isPasswordVisible) {
            togglePasswordVisibility()
        }
    }
}