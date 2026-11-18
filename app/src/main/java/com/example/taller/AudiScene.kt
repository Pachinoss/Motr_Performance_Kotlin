package com.example.taller

import android.animation.ValueAnimator
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import androidx.core.view.isVisible
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.filament.MaterialInstance
import io.github.sceneview.SceneView
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import io.github.sceneview.math.Scale
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.ImageNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import kotlinx.coroutines.CancellationException
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal class AudiScene(private val panel: View) {
    private val surface = panel.findViewById<FrameLayout>(R.id.audi_surface)
    private val loading = panel.findViewById<View>(R.id.audi_loading)
    private val error = panel.findViewById<View>(R.id.audi_error)

    private var route = "inicio"
    private var keyboardVisible = false
    private var scene: TallerSceneView? = null
    private var car: Node? = null
    private var hinge: Node? = null
    private var engineImage: ImageNode? = null
    var hoodOpen by mutableStateOf(false)
        private set
    var hoodAvailable by mutableStateOf(false)
        private set
    private var hoodAngle = 0f
    private var dragDegrees = 0f
    private var scrollDegrees = 0f
    private var cameraTarget = Position(0f, 1f, 0f)
    private var cameraAnimation: ValueAnimator? = null
    private var hoodAnimation: ValueAnimator? = null

    fun toggleHood() {
        moveHood(!hoodOpen)
    }

    fun rotateWithDrag(degrees: Float) {
        if (route != "inicio") return
        dragDegrees = (dragDegrees + degrees) % 360f
        turnCar()
    }

    fun showScreen(newRoute: String) {
        if (route == newRoute) return
        route = newRoute
        updateVisibility()
        if (car != null) {
            moveHood(route == "cita")
            moveCamera(animate = true)
        }
    }

    fun showKeyboard(visible: Boolean) {
        if (keyboardVisible == visible) return
        keyboardVisible = visible
        updateVisibility()
    }

    fun rotateWithScroll(fraction: Float) {
        scrollDegrees = fraction * 360f
        if (route == "inicio") turnCar()
    }

    fun cancelAnimations() {
        cameraAnimation?.cancel()
        hoodAnimation?.cancel()
    }

    suspend fun loadScene() {
        try {
            val view = TallerSceneView(surface.context)
            scene = view
            view.setZOrderOnTop(false)
            // La corrección gamma mantiene el brillo y los colores del modelo.
            view.view.isPostProcessingEnabled = true
            view.skybox = null
            view.renderer.clearOptions = view.renderer.clearOptions.apply {
                clear = true
                clearColor = floatArrayOf(0.015f, 0.015f, 0.02f, 1f)
            }
            view.cameraNode.focalLength = 31.26
            view.contentDescription = surface.resources.getString(R.string.audi_model_description)
            surface.addView(view, FrameLayout.LayoutParams(-1, -1))
            addBackdrop(view)

            val model = checkNotNull(view.modelLoader.loadModelInstance("Img/AudiA4.glb"))
            val audi = ModelNode(model, autoAnimate = false, scaleToUnits = 8f)
            val scale = audi.scale.x
            audi.position = Position(
                -audi.center.x * scale,
                (audi.halfExtent.y - audi.center.y) * scale,
                -audi.center.z * scale
            )
            val turntable = Node(view.engine)
            car = turntable
            turntable.addChildNode(audi)
            addPlatform(view, turntable)
            addHood(view, turntable, audi)
            view.addChildNode(turntable)
            moveHood(route == "cita")
            moveCamera(animate = false)
            loading.isVisible = false
            view.loadingModel = false
            view.requestRender()
            updateVisibility()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            showLoadError(failure)
        } catch (failure: LinkageError) {
            showLoadError(failure)
        }
    }

    private fun addBackdrop(view: SceneView) {
        val width = panel.width.coerceAtLeast(1)
        val height = panel.height.coerceAtLeast(1)
        val imageScale = minOf(1f, 720f / width)
        val picture = Bitmap.createBitmap(
            (width * imageScale).toInt().coerceAtLeast(1),
            (height * imageScale).toInt().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        val garage = GarageBackdrop(panel.context)
        garage.layout(0, 0, width, height)
        val canvas = Canvas(picture)
        canvas.scale(imageScale, imageScale)
        garage.draw(canvas)

        // La persiana sigue a la cámara, siempre por detrás del coche.
        val aspect = width.toFloat() / height
        val backgroundHeight = 24f
        val background = ImageNode(
            materialLoader = view.materialLoader,
            bitmap = picture,
            size = Size(backgroundHeight * aspect, backgroundHeight, 0f),
            normal = Position(0f, 0f, 1f)
        )
        background.parent = view.cameraNode
        background.position = Position(0f, 0f, -30f)
        view.addChildNode(background)
        view.addOnLayoutChangeListener { _, left, top, right, bottom, _, _, _, _ ->
            val newAspect = (right - left).toFloat() / (bottom - top).coerceAtLeast(1)
            background.scale = Scale(newAspect / aspect, 1f, 1f)
        }
    }

    private fun addPlatform(view: SceneView, parent: Node) {
        // Colores, metal y rugosidad de la plataforma de la web.
        // Estos materiales solo se aplican al elevador, nunca a la pintura del Audi.
        val bodyMaterial = view.materialLoader.createColorInstance(
            color = Color.rgb(38, 41, 45), metallic = .78f, roughness = .30f
        )
        val steelMaterial = view.materialLoader.createColorInstance(
            color = Color.rgb(146, 151, 156), metallic = .88f, roughness = .24f
        )
        val rubberMaterial = view.materialLoader.createColorInstance(
            color = Color.rgb(21, 23, 25), metallic = .12f, roughness = .86f,
            // La goma debe seguir oscura bajo el entorno luminoso de Filament.
            reflectance = .10f
        )
        val redMaterial = view.materialLoader.createColorInstance(
            color = Color.rgb(227, 38, 46), metallic = .28f, roughness = .42f
        )
        parent.addChildNode(CylinderNode(
            view.engine, radius = 4.65f, height = .24f, sideCount = 64,
            center = Position(0f, -.145f, 0f), materialInstance = bodyMaterial
        ))
        parent.addChildNode(CylinderNode(
            view.engine, radius = 4.68f, height = .055f, sideCount = 64,
            center = Position(0f, -.29f, 0f), materialInstance = steelMaterial
        ))
        parent.addChildNode(CylinderNode(
            view.engine, radius = 4.48f, height = .025f, sideCount = 64,
            center = Position(0f, -.0125f, 0f), materialInstance = rubberMaterial
        ))
        addPlatformRing(view, parent, radius = 4.35f, width = .07f, material = redMaterial)
        addPlatformRing(view, parent, radius = 4.43f, width = .036f, material = steelMaterial)
    }

    private fun addPlatformRing(
        view: SceneView, parent: Node, radius: Float, width: Float, material: MaterialInstance
    ) {
        // Un aro plano con pocos triángulos mantiene visible el rojo sin otro disco reflectante.
        val sides = 64
        val vertices = mutableListOf<Geometry.Vertex>()
        val indices = mutableListOf<Int>()
        for (side in 0..sides) {
            val angle = (2.0 * Math.PI * side / sides).toFloat()
            for (edge in listOf(radius + width / 2f, radius - width / 2f)) {
                vertices += Geometry.Vertex(
                    position = Position(cos(angle) * edge, .015f, sin(angle) * edge),
                    normal = Position(0f, 1f, 0f)
                )
            }
            if (side < sides) {
                val start = side * 2
                indices += listOf(start, start + 1, start + 2, start + 1, start + 3, start + 2)
            }
        }
        val geometry = Geometry.Builder().vertices(vertices).indices(indices).build(view.engine)
        parent.addChildNode(GeometryNode(view.engine, geometry, material))
    }

    private fun addHood(view: SceneView, parent: Node, audi: ModelNode) {
        val parts = audi.renderableNodes.filter { it.name?.contains("LOD_A_HOOD_", ignoreCase = true) == true }
        if (parts.isEmpty()) return

        // El eje está en el borde del capó que toca el parabrisas.
        val pivot = Node(view.engine)
        pivot.position = Position(0f, 1.53f, 1.54f)
        parent.addChildNode(pivot)
        parts.forEach { part ->
            val closedTransform = part.worldTransform
            part.parent = pivot
            part.worldTransform = closedTransform
        }
        hinge = pivot
        hoodAvailable = true
        engineImage = ImageNode(
            materialLoader = view.materialLoader,
            size = Size(2.14f, 0f, 1.87f),
            bitmap = cutOutEngine()
        ).apply {
            position = Position(0f, 1.50f, 2.76f)
            isVisible = false
            parent.addChildNode(this)
        }
    }

    private fun cutOutEngine(): Bitmap {
        val options = BitmapFactory.Options().apply { inSampleSize = 2 }
        val photo = BitmapFactory.decodeResource(panel.resources, R.drawable.motor, options)
        val result = Bitmap.createBitmap(photo.width, photo.height, Bitmap.Config.ARGB_8888)
        val contour = Path()
        engineOutline.forEachIndexed { index, (x, y) ->
            val pixelX = (0.5f + x) * photo.width
            val pixelY = (0.5f - y) * photo.height
            if (index == 0) contour.moveTo(pixelX, pixelY) else contour.lineTo(pixelX, pixelY)
        }
        contour.close()
        val canvas = Canvas(result)
        canvas.clipPath(contour)
        canvas.drawBitmap(photo, 0f, 0f, null)
        return result
    }

    private fun moveHood(open: Boolean) {
        val pivot = hinge ?: return
        hoodOpen = open
        hoodAnimation?.cancel()
        hoodAnimation = ValueAnimator.ofFloat(hoodAngle, if (open) -65f else 0f).apply {
            duration = 850L
            addUpdateListener {
                hoodAngle = it.animatedValue as Float
                pivot.rotation = Rotation(hoodAngle, 0f, 0f)
                engineImage?.isVisible = hoodAngle < -15f
                scene?.requestRender()
            }
            start()
        }
    }

    private fun updateVisibility() {
        panel.isVisible = !keyboardVisible && route in cameraPoses
    }

    private fun showLoadError(failure: Throwable? = null) {
        if (failure != null) Log.w("AudiScene", "No se pudo abrir AudiA4.glb", failure)
        cancelAnimations()
        surface.removeAllViews()
        scene = null
        car = null
        hinge = null
        hoodAvailable = false
        engineImage = null
        loading.isVisible = false
        error.isVisible = true
        updateVisibility()
    }

    private fun turnCar() {
        val extraRotation = if (route == "inicio") dragDegrees + scrollDegrees else 0f
        car?.rotation = Rotation(0f, -90f + extraRotation, 0f)
        scene?.requestRender()
    }

    private fun moveCamera(animate: Boolean) {
        cameraAnimation?.cancel()
        val view = scene ?: return
        val pose = cameraPoses[route] ?: return
        turnCar()
        if (!animate) {
            setCamera(view, pose.eye, pose.target)
            return
        }

        val startEye = view.cameraNode.worldPosition
        val startTarget = cameraTarget
        val outside = hypot(startEye.x, startEye.z) > 3f && hypot(pose.eye.x, pose.eye.z) > 3f
        cameraAnimation = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1100L
            addUpdateListener {
                val fraction = it.animatedValue as Float
                val eye = if (outside) orbit(startEye, pose.eye, fraction) else between(startEye, pose.eye, fraction)
                setCamera(view, eye, between(startTarget, pose.target, fraction))
            }
            start()
        }
    }

    private fun setCamera(view: SceneView, eye: Position, target: Position) {
        view.cameraNode.worldPosition = eye
        view.cameraNode.lookAt(target, smooth = false)
        cameraTarget = target
        scene?.requestRender()
    }

    private fun orbit(start: Position, end: Position, fraction: Float): Position {
        val from = atan2(start.z, start.x)
        val difference = atan2(end.z, end.x) - from
        val angle = from + atan2(sin(difference), cos(difference)) * fraction
        val radius = mix(hypot(start.x, start.z), hypot(end.x, end.z), fraction)
        val height = mix(start.y, end.y, fraction) + sin(Math.PI.toFloat() * fraction) * 0.65f
        return Position(cos(angle) * radius, height, sin(angle) * radius)
    }

    private fun between(start: Position, end: Position, fraction: Float) = Position(
        mix(start.x, end.x, fraction), mix(start.y, end.y, fraction), mix(start.z, end.z, fraction)
    )

    private fun mix(start: Float, end: Float, fraction: Float) = start + (end - start) * fraction

    private data class CameraPose(val eye: Position, val target: Position)

    private companion object {
        // Silueta usada en la web para recortar el fondo de la foto del motor.
        val engineOutline = listOf(
            -.25f to .46f, .25f to .46f, .36f to .43f, .40f to .40f, .46f to .30f,
            .475f to .23f, .475f to -.06f, .43f to -.20f, .40f to -.32f, .34f to -.40f,
            .25f to -.455f, -.25f to -.455f, -.34f to -.40f, -.40f to -.32f,
            -.43f to -.20f, -.475f to -.06f, -.475f to .23f, -.46f to .30f,
            -.40f to .40f, -.36f to .43f
        )

        // Posiciones del Audi original, centrado, girado -90° y escalado a ocho unidades.
        val cameraPoses = mapOf(
            "inicio" to CameraPose(Position(0f, 2.4f, 8.5f), Position(0f, 1f, 0f)),
            "servicios" to CameraPose(Position(-6.46f, 2.34f, -7.01f), Position(-2.46f, 0.64f, -2.31f)),
            "contacto" to CameraPose(Position(9f, 3f, 0f), Position(0f, 1f, 0f)),
            "cita" to CameraPose(Position(-6.28f, 6.1f, 0f), Position(-2.68f, 1.29f, 0f)),
            "register" to CameraPose(Position(2.3f, 1.11f, 4.94f), Position(2.3f, 0.61f, 1.34f)),
            "login" to CameraPose(Position(-2.38f, 1.08f, -4.94f), Position(-2.38f, 0.58f, -1.34f)),
            "recuperar" to CameraPose(Position(-2.38f, 1.08f, -4.94f), Position(-2.38f, 0.58f, -1.34f)),
            "vehicles" to CameraPose(Position(0.78f, 1.95f, 0.21f), Position(-0.97f, 1.40f, 0.21f))
        )
    }
}


