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
import com.google.firebase.firestore.FirebaseFirestore

class RegistroFragment : Fragment() {

    private lateinit var usuario: EditText
    private lateinit var correo: EditText
    private lateinit var contrasena: EditText
    private lateinit var confirmarContrasena: EditText
    private lateinit var btnToggleContrasena: ImageView
    private lateinit var btnToggleConfirmarContrasena: ImageView
    private lateinit var btnRegistrar: Button
    private lateinit var btnVolver: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var isPasswordVisible: Boolean = false
    private var isConfirmPasswordVisible: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_registro, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        initViews(view)
        setupListeners()
    }

    private fun initViews(view: View) {
        usuario = view.findViewById(R.id.editTextRegistroUsuario)
        correo = view.findViewById(R.id.editTextRegistroCorreo)
        contrasena = view.findViewById(R.id.editTextRegistroContrasena)
        confirmarContrasena = view.findViewById(R.id.editTextRegistroConfirmarContrasena)
        btnToggleContrasena = view.findViewById(R.id.btnToggleRegistroContrasena)
        btnToggleConfirmarContrasena = view.findViewById(R.id.btnToggleRegistroConfirmarContrasena)
        btnRegistrar = view.findViewById(R.id.btnRegistrarUsuario)
        btnVolver = view.findViewById(R.id.btnVolverLogin)
    }

    private fun setupListeners() {
        btnVolver.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnToggleContrasena.setOnClickListener {
            togglePasswordVisibility()
        }

        btnToggleConfirmarContrasena.setOnClickListener {
            toggleConfirmPasswordVisibility()
        }

        btnRegistrar.setOnClickListener {
            registrarUsuarioFirebase()
        }
    }

    private fun registrarUsuarioFirebase() {
        val userText = usuario.text.toString().trim()
        val emailText = correo.text.toString().trim()
        val passText = contrasena.text.toString().trim()
        val confirmPassText = confirmarContrasena.text.toString().trim()

        if (userText.isEmpty()) {
            usuario.error = "Ingrese su nombre de usuario"
            usuario.requestFocus()
            return
        }

        if (emailText.isEmpty()) {
            correo.error = "Ingrese su correo electrónico"
            correo.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(emailText).matches()) {
            correo.error = "Ingrese un correo electrónico válido"
            correo.requestFocus()
            return
        }

        if (passText.isEmpty()) {
            contrasena.error = "Ingrese una contraseña"
            contrasena.requestFocus()
            return
        }

        if (passText.length < 6) {
            contrasena.error = "La contraseña debe tener al menos 6 caracteres"
            contrasena.requestFocus()
            return
        }

        if (passText != confirmPassText) {
            confirmarContrasena.error = "Las contraseñas no coinciden"
            confirmarContrasena.requestFocus()
            return
        }

        btnRegistrar.isEnabled = false

        auth.createUserWithEmailAndPassword(emailText, passText)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""
                    val datosUsuario = hashMapOf(
                        "uid" to uid,
                        "usuario" to userText,
                        "correo" to emailText
                    )

                    db.collection("usuarios").document(uid)
                        .set(datosUsuario)
                        .addOnCompleteListener {
                            Toast.makeText(
                                requireContext(),
                                "¡Usuario registrado exitosamente!",
                                Toast.LENGTH_SHORT
                            ).show()
                            // Firebase inicia sesión al crear la cuenta: se cierra para que ingrese desde el Login
                            auth.signOut()
                            parentFragmentManager.popBackStack()
                        }
                } else {
                    btnRegistrar.isEnabled = true
                    Toast.makeText(
                        requireContext(),
                        "Error al registrar: ${task.exception?.message}",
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

    private fun toggleConfirmPasswordVisibility() {
        if (isConfirmPasswordVisible) {
            confirmarContrasena.transformationMethod = PasswordTransformationMethod.getInstance()
            btnToggleConfirmarContrasena.setImageResource(R.drawable.ic_eye_off)
            isConfirmPasswordVisible = false
        } else {
            confirmarContrasena.transformationMethod = HideReturnsTransformationMethod.getInstance()
            btnToggleConfirmarContrasena.setImageResource(R.drawable.ic_eye)
            isConfirmPasswordVisible = true
        }
        confirmarContrasena.setSelection(confirmarContrasena.text.length)
    }
}