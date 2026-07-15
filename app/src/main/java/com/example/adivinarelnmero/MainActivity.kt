package com.example.adivinarelnmero

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.*
import kotlinx.coroutines.delay

// Modelo de datos para cada entrada del ranking
data class EntradaRanking(val nombre: String, val tiempo: Long, val gano: Boolean)

// Lista global del ranking, persiste mientras la app este abierta
val ranking = mutableStateListOf<EntradaRanking>()

// Activity principal, punto de entrada de la app
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                // Controlador de navegacion entre pantallas
                val navController = rememberNavController()

                // Define las rutas disponibles en la app
                NavHost(navController = navController, startDestination = "inicio") {
                    composable("inicio") { PantallaInicio(navController) }
                    composable("juego/{nombre}") { back ->
                        // Recupera el nombre del jugador desde los argumentos de la ruta
                        val nombre = back.arguments?.getString("nombre") ?: "Jugador"
                        PantallaJuego(navController, nombre)
                    }
                    composable("ranking") { PantallaRanking(navController) }
                }
            }
        }
    }
}

// Pantalla de inicio donde el jugador ingresa su nombre antes de jugar
@Composable
fun PantallaInicio(nav: NavController) {
    var nombre by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Adivina el Numero", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Tienes 3 intentos para adivinar\nun numero entre 1 y 100")

        Spacer(Modifier.height(24.dp))

        // Campo de texto para el nombre del jugador
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it; error = false },
            label = { Text("Tu nombre") },
            isError = error,
            singleLine = true
        )

        // Mensaje de error si el jugador no ingreso su nombre
        if (error) Text("Ingresa tu nombre", color = MaterialTheme.colorScheme.error)

        Spacer(Modifier.height(16.dp))

        // Boton para iniciar el juego, valida que el nombre no este vacio
        Button(onClick = {
            if (nombre.isBlank()) error = true
            else nav.navigate("juego/${nombre.trim()}")
        }) {
            Text("Jugar")
        }

        Spacer(Modifier.height(8.dp))

        // Boton para ir directamente al ranking
        OutlinedButton(onClick = { nav.navigate("ranking") }) {
            Text("Ver Ranking")
        }
    }
}

// Pantalla principal del juego donde el jugador adivina el numero
@Composable
fun PantallaJuego(nav: NavController, nombre: String) {
    // Numero secreto generado una sola vez al entrar a la pantalla
    val numeroSecreto = remember { (1..100).random() }
    var input by remember { mutableStateOf("") }

    // Lista de mensajes con el resultado de cada intento
    var mensajes by remember { mutableStateOf(listOf<String>()) }
    var intentos by remember { mutableIntStateOf(0) }
    var juegoTerminado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    // Cronometro que cuenta el tiempo transcurrido en milisegundos
    var tiempoMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(juegoTerminado) {
        // Se ejecuta cada 100ms mientras el juego no haya terminado
        while (!juegoTerminado) {
            delay(100)
            tiempoMs += 100
        }
    }

    // Funcion que valida el numero ingresado y procesa el intento del jugador
    fun validar() {
        val numero = input.toIntOrNull()

        // Verifica que el input sea un numero valido dentro del rango permitido
        if (numero == null || numero < 1 || numero > 100) {
            error = "Ingresa un numero valido entre 1 y 100"
            return
        }
        error = ""

        // El while controla que no se procesen mas de 3 intentos
        while (intentos < 3) {
            val intento = intentos + 1

            // Compara el numero ingresado con el secreto y genera la pista correspondiente
            val mensaje = when {
                numero == numeroSecreto ->
                    "Intento $intento: CORRECTO! Adivinaste el numero"
                numero < numeroSecreto ->
                    "Intento $intento: $numero es muy BAJO — el numero secreto es mayor"
                else ->
                    "Intento $intento: $numero es muy ALTO — el numero secreto es menor"
            }

            // Agrega el resultado del intento al historial y limpia el campo
            mensajes = mensajes + mensaje
            intentos++
            input = ""

            // Termina el juego si el jugador acerto o agoto los intentos
            if (numero == numeroSecreto || intentos >= 3) {
                juegoTerminado = true
                val gano = numero == numeroSecreto

                // Guarda el resultado en el ranking y lo ordena
                ranking.add(EntradaRanking(nombre, tiempoMs, gano))
                ranking.sortWith(compareByDescending<EntradaRanking> { it.gano }.thenBy { it.tiempo })
            }
            break
        }
    }

    // Convierte los milisegundos a formato mm:ss para mostrar en pantalla
    val segundos = tiempoMs / 1000
    val tiempoFormato = "%02d:%02d".format(segundos / 60, segundos % 60)

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        // Informacion del jugador y tiempo actual
        Text("Jugador: $nombre", fontWeight = FontWeight.SemiBold)
        Text(tiempoFormato, fontSize = 18.sp)

        Spacer(Modifier.height(16.dp))

        // Muestra el historial de intentos anteriores
        mensajes.forEach { msg ->
            Text(msg, modifier = Modifier.padding(vertical = 4.dp))
        }

        Spacer(Modifier.height(16.dp))

        if (!juegoTerminado) {
            // Indica cuantos intentos le quedan al jugador
            Text("Intentos restantes: ${3 - intentos}", fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))

            // Campo de texto que solo acepta digitos, limitado a 3 caracteres
            OutlinedTextField(
                value = input,
                onValueChange = { new ->
                    if (new.all { it.isDigit() } && new.length <= 3) {
                        input = new
                        error = ""
                    }
                },
                label = { Text("Tu numero (1-100)") },
                isError = error.isNotEmpty(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            // Mensaje de error si el numero ingresado no es valido
            if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)

            Spacer(Modifier.height(12.dp))

            // Boton que dispara la validacion del intento actual
            Button(onClick = { validar() }) {
                Text("Validar")
            }

        } else {
            // Resultado final: muestra si gano o perdio y el numero secreto
            val gano = mensajes.lastOrNull()?.contains("CORRECTO") == true
            Spacer(Modifier.height(8.dp))
            Text(
                if (gano) "Ganaste en $tiempoFormato!"
                else "El numero era $numeroSecreto. Suerte la proxima!",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(Modifier.height(16.dp))

            // Inicia una nueva partida con el mismo jugador
            Button(onClick = { nav.navigate("juego/$nombre") { popUpTo("inicio") } }) {
                Text("Jugar de nuevo")
            }
            Spacer(Modifier.height(8.dp))

            // Navega al ranking al terminar la partida
            OutlinedButton(onClick = { nav.navigate("ranking") { popUpTo("inicio") } }) {
                Text("Ver Ranking")
            }
        }
    }
}

// Pantalla que muestra la tabla de posiciones de todos los jugadores
@Composable
fun PantallaRanking(nav: NavController) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Ranking", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        if (ranking.isEmpty()) {
            // Mensaje cuando todavia no se ha jugado ninguna partida
            Text("Aun no hay partidas registradas.")
        } else {
            // Lista desplazable con cada entrada del ranking
            LazyColumn {
                itemsIndexed(ranking) { i, entrada ->
                    // Asigna posicion a los tres primeros lugares
                    val posicion = when (i) { 0 -> "1ro"; 1 -> "2do"; 2 -> "3ro"; else -> "#${i + 1}" }
                    val seg = entrada.tiempo / 1000
                    val tiempo = "%02d:%02d".format(seg / 60, seg % 60)
                    val estado = if (entrada.gano) "Gano" else "Perdio"

                    Text(
                        "$posicion  ${entrada.nombre}  —  $tiempo  —  $estado",
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    HorizontalDivider()
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Boton para volver a la pantalla anterior
        OutlinedButton(onClick = { nav.popBackStack() }) {
            Text("Volver")
        }
    }
}