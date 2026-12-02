# 🧊 AIFridge — Nevera inteligente con Firebase e IA

App Android en **Kotlin** para gestionar tu nevera o despensa: añade tus ingredientes, controla las fechas de caducidad y pide a **Gemini** una receta con lo que tienes.

Práctica del módulo optativo **A1-P · Backend al núvol** del CFGS **DAM** en el **INS Marianao**.

---

## ✨ Funcionalidades

- 🔐 **Login y registro** con email y contraseña (Firebase Authentication)
  - Validación de todos los campos a la vez, con errores en cada campo
  - Contraseña de 6 caracteres o más, y confirmación de contraseña
  - Errores de Firebase mostrados al usuario sin borrar lo que ha escrito
- 🥚 **CRUD de ingredientes** en Cloud Firestore
  - Añadir, listar, editar (pulsando un ingrediente) y borrar con confirmación
  - Lista en tiempo real con `addSnapshotListener`
  - Cada usuario solo ve **su propia nevera**
- 📅 **Fecha de caducidad** con selector de fecha
- 🍳 **Sugerencia de recetas con IA** (Firebase AI Logic · Gemini)
  - Diálogo de carga mientras se genera la receta
  - Receta en Markdown renderizada con **Markwon**
- 🚪 **Cerrar sesión** desde la barra superior

---

## 🛠️ Tecnologías

| Tecnología | Uso |
|---|---|
| Kotlin | Lenguaje de la app |
| Material 3 | Componentes y tema visual |
| Firebase Authentication | Login y registro |
| Cloud Firestore | Base de datos de ingredientes |
| Firebase AI Logic (Gemini) | Generación de recetas |
| Markwon | Renderizado de Markdown |
| View Binding | Acceso a las vistas |

---

## 📱 Pantallas

| Pantalla | Activity | Layout |
|---|---|---|
| Login | `ui/LoginActivity` | `activity_login.xml` |
| Registro | `ui/RegisterActivity` | `activity_register.xml` |
| Nevera | `ui/FridgeActivity` | `activity_fridge.xml` + `item_ingredient.xml` |
| Receta | `ui/RecipeActivity` | `activity_recipe.xml` |

<!-- Añade aquí tus capturas:
| Login | Registro | Nevera | Receta |
|---|---|---|---|
| ![](docs/login.png) | ![](docs/register.png) | ![](docs/fridge.png) | ![](docs/recipe.png) |
-->

---

## 🗂️ Modelo de datos

Los ingredientes se guardan en una subcolección por usuario:

```
users/{uid}/ingredients/{ingredientId}
```

| Campo | Tipo | Obligatorio |
|---|---|---|
| `name` | String | ✅ |
| `quantity` | Int | ✅ |
| `unit` | String? | ❌ |
| `category` | String? | ❌ |
| `expiration` | Date? | ❌ |
| `addedAt` | Date | ✅ |

**Unidades:** units, grams, kg, liters, ml, packs
**Categorías:** Fruit & Vegs, Meat & Fish, Dairy & Eggs, Bakery & Bread, Grains & Pasta, Sauces & Condiments, Drinks, Leftovers, Other

---

## 🔒 Firestore Security Rules

Están en [`firestore.rules`](firestore.rules) y publicadas en la consola de Firebase:

- Cada usuario solo puede leer y escribir **sus** ingredientes (`users/{uid}/ingredients`).
- Al crear o editar, se comprueba que el ingrediente tiene nombre y una cantidad mayor que 0.
- Todo lo demás está prohibido.

```
match /users/{userId}/ingredients/{ingredientId} {
  allow read, delete: if isOwner(userId);
  allow create, update: if isOwner(userId) && isValidIngredient();
}
```

---

## 🛡️ App Check

La IA está protegida con **Firebase App Check** (modo **Aplicado**): Firebase solo acepta llamadas a la IA que llevan un token válido de esta app.

La app usa el proveedor *debug* (`AIFridgeApp.kt`). En modo debug guarda en el dispositivo un **token fijo ya registrado** en la consola de Firebase, así que la IA funciona en cualquier emulador sin tener que registrar nada.

---

## 🧩 Estructura del código

Patrón **Repository**: las pantallas nunca llaman a Firebase directamente.

```
cat.institutmarianao.aifridge
├── AIFridgeApp            → configura Firebase y App Check al arrancar
├── data                   → datos y Firebase
│   ├── AuthRepository         (Authentication)
│   ├── IngredientRepository   (Firestore)
│   ├── RecipeRepository       (IA: Firebase AI Logic)
│   ├── ItemIngredient         (modelo del ingrediente)
│   ├── IngredientOptions      (códigos de unidades y categorías)
│   ├── FormValidator          (validaciones de los formularios)
│   └── DateUtils              (formato de fechas y avisos de caducidad)
└── ui                     → pantallas
    ├── LoginActivity, RegisterActivity, FridgeActivity, RecipeActivity
    ├── IngredientAdapter      (lista de ingredientes)
    ├── AuthErrorMessages      (errores de Firebase traducidos)
    └── LogoutDialog           (cerrar sesión con confirmación)
```

---

## 💡 Detalles y mejoras

- **Rendimiento:** listener de Firestore que se activa en `onStart` y se para en `onStop`; llamada a la IA asíncrona con corrutinas; `ListAdapter` + `DiffUtil` para repintar solo lo que cambia.
- **Robustez:** errores controlados en todas las llamadas a Firebase y confirmación antes de borrar o cerrar sesión.
- **Rotación:** versión horizontal de la nevera (`layout-land`) y el formulario no se pierde al girar la pantalla.
- **Imagen de marca:** tema propio en naranja "cocina", icono propio, logo en el login y el registro, y pantalla de inicio (splash) con el logo.
- **Avisos de caducidad:** los ingredientes caducados se marcan en rojo y los que caducan en 3 días o menos, en naranja ("Expires tomorrow", "Expires in 2 days"...).
- **Nevera vacía:** cuando no hay ingredientes se muestra un mensaje en lugar de una lista en blanco.
- **Idiomas:** inglés (por defecto), castellano y francés, según el idioma del móvil. En Firestore se guarda un código fijo para las unidades y categorías (`"grams"`), y en pantalla se muestra traducido, así los datos no dependen del idioma. La IA escribe la receta en el idioma de la app, y los errores habituales de Firebase también se traducen.
- **Tests unitarios:** `FormValidatorTest` (validaciones) y `DateUtilsTest` (avisos de caducidad).
- **Logs:** errores registrados con `Log` en los repositorios.

---

## 🚀 Cómo ejecutarlo

1. Clona el repositorio y entra en la carpeta de esta práctica:
   ```bash
   git clone https://github.com/marouan-sh/OPTATIVA.git
   cd OPTATIVA/AIFridge
   ```
   En Android Studio abre **solo la carpeta `AIFridge`** (*File → Open*), no la raíz del repositorio.
2. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com/) y añade una app Android con el mismo `applicationId`.
3. Descarga el archivo `google-services.json` y ponlo en `AIFridge/app/`.
4. En Firebase activa:
   - **Authentication** → proveedor *Email/Password*
   - **Firestore Database** (y publica las reglas de `firestore.rules`)
   - **AI Logic** → *Gemini Developer API*
   - **App Check** → registrar el token debug que usa `AIFridgeApp.kt` (ver el apartado App Check)
5. Abre el proyecto en Android Studio, sincroniza Gradle y ejecuta.

> ⚠️ El archivo `google-services.json` no está en el repositorio por seguridad.

---

## ✅ Estado

- [x] Login con validación y errores de Firebase
- [x] Registro con validación y confirmación de contraseña
- [x] CRUD de ingredientes en Firestore
- [x] Borrado con diálogo de confirmación
- [x] Generación de receta con Gemini
- [x] Pantalla de receta con Markwon
- [x] Layout adaptado a horizontal
- [x] App Check, tema e icono propios, tests unitarios
- [x] Logo, splash, avisos de caducidad y mensaje de nevera vacía
- [x] App traducida: inglés, castellano y francés

---

## 👤 Autor

**Marouan Sanhaji** — CFGS DAM · INS Marianao

[GitHub](https://github.com/marouan-sh) · [LinkedIn](https://www.linkedin.com/in/marouan-sanhaji-79922335b)
