package cl.duoc.mpazpro.data.repository

import cl.duoc.mpazpro.data.remote.ResultadosApi
import cl.duoc.mpazpro.data.remote.dto.ResultadoDto
import cl.duoc.mpazpro.respuestaExitosa
import cl.duoc.mpazpro.respuestaFallida
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Pruebas del repositorio remoto. Se mockea ResultadosApi (la red) para probar
 * como el repositorio traduce cada respuesta HTTP a un Result.
 */
class ResultadosRemoteRepositoryTest : FunSpec({

    val api = mockk<ResultadosApi>()
    val repository = ResultadosRemoteRepository(api)
    val resultado = ResultadoDto(
        id = 1,
        estudianteFicticioId = 1,
        oaId = 2,
        puntaje = 80,
        intentosUsados = 1,
        fechaRegistro = 1700000000000L
    )

    test("listar devuelve la lista cuando el servidor responde 200") {
        coEvery { api.listar(any(), any()) } returns respuestaExitosa(listOf(resultado))

        val resultadoLlamada = repository.listar()

        resultadoLlamada.isSuccess shouldBe true
        resultadoLlamada.getOrNull() shouldBe listOf(resultado)
    }

    test("listar entrega un fallo con el codigo cuando el servidor responde 500") {
        coEvery { api.listar(any(), any()) } returns respuestaFallida<List<ResultadoDto>>(500)

        val resultadoLlamada = repository.listar()

        resultadoLlamada.isFailure shouldBe true
        resultadoLlamada.exceptionOrNull()?.message shouldContain "500"
    }

    test("crear informa que el servidor rechazo los datos cuando responde 400") {
        coEvery { api.crear(resultado) } returns respuestaFallida<ResultadoDto>(400)

        val resultadoLlamada = repository.crear(resultado)

        resultadoLlamada.isFailure shouldBe true
        resultadoLlamada.exceptionOrNull()?.message shouldContain "400"
    }

    test("obtener informa que el resultado no existe cuando responde 404") {
        coEvery { api.obtener(99) } returns respuestaFallida<ResultadoDto>(404)

        val resultadoLlamada = repository.obtener(99)

        resultadoLlamada.isFailure shouldBe true
        resultadoLlamada.exceptionOrNull()?.message shouldContain "404"
    }

    test("informa cuando el servidor rechaza la identidad (401) o el permiso (403)") {
        coEvery { api.listar(2, null) } returns respuestaFallida<List<ResultadoDto>>(403)
        coEvery { api.listar(null, null) } returns respuestaFallida<List<ResultadoDto>>(401)

        repository.listar(estudianteId = 2).exceptionOrNull()?.message shouldBe "No tienes permiso para esta acción (403)."
        repository.listar().exceptionOrNull()?.message shouldBe "Falta identificar al usuario (401). Vuelve a iniciar sesión."
    }

    test("actualizar envia el id y el cuerpo a la API y devuelve el resultado") {
        coEvery { api.actualizar(1, resultado) } returns respuestaExitosa(resultado)

        val resultadoLlamada = repository.actualizar(1, resultado)

        resultadoLlamada.getOrNull() shouldBe resultado
        coVerify(exactly = 1) { api.actualizar(1, resultado) }
    }

    test("eliminar devuelve exito cuando el servidor responde bien") {
        coEvery { api.eliminar(5) } returns respuestaExitosa(Unit)

        repository.eliminar(5).isSuccess shouldBe true
    }

    test("una respuesta exitosa sin cuerpo se trata como fallo") {
        coEvery { api.obtener(1) } returns respuestaExitosa<ResultadoDto>(null)

        val resultadoLlamada = repository.obtener(1)

        resultadoLlamada.isFailure shouldBe true
        resultadoLlamada.exceptionOrNull()?.message shouldContain "sin datos"
    }

    test("una excepcion de red se convierte en un mensaje de conexion") {
        coEvery { api.listar(any(), any()) } throws IOException("sin red")

        val resultadoLlamada = repository.listar()

        resultadoLlamada.isFailure shouldBe true
        resultadoLlamada.exceptionOrNull()?.message shouldContain "No se pudo conectar"
    }

    test("una cancelacion de la corrutina no se oculta como error de red") {
        coEvery { api.listar(any(), any()) } throws CancellationException("cancelado")

        shouldThrow<CancellationException> { repository.listar() }
    }

    test("el repositorio se puede crear con el cliente Retrofit por defecto") {
        ResultadosRemoteRepository() shouldNotBe null
    }

    test("las cinco operaciones funcionan cuando la llamada de red se suspende antes de responder") {
        coEvery { api.listar(any(), any()) } coAnswers { delay(1); respuestaExitosa(listOf(resultado)) }
        coEvery { api.obtener(1) } coAnswers { delay(1); respuestaExitosa(resultado) }
        coEvery { api.crear(resultado) } coAnswers { delay(1); respuestaExitosa(resultado) }
        coEvery { api.actualizar(1, resultado) } coAnswers { delay(1); respuestaExitosa(resultado) }
        coEvery { api.eliminar(1) } coAnswers { delay(1); respuestaExitosa(Unit) }

        repository.listar().getOrNull() shouldBe listOf(resultado)
        repository.obtener(1).getOrNull() shouldBe resultado
        repository.crear(resultado).getOrNull() shouldBe resultado
        repository.actualizar(1, resultado).getOrNull() shouldBe resultado
        repository.eliminar(1).isSuccess shouldBe true
    }
})
