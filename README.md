# SmartPantry (TAES)

SmartPantry helps households keep track of their food, reduce waste, and plan meals.

## What can you do with SmartPantry?

- **Manage household profiles:** choose serving sizes, dietary preferences, allergies, and ingredients to avoid.
- **Keep track of your pantry:** add products by scanning a barcode or entering them manually, then edit quantities and units or remove items.
- **Spot food that is expiring:** see warnings for products approaching their expiry date.
- **Find meal ideas:** search for recipes using pantry ingredients or generate recipes with AI.
- **Save and cook recipes:** organize saved recipes into collections and follow cooking steps with timers.
- **Manage your shopping list:** add items manually or from a recipe's missing ingredients, mark purchases, and transfer them to the pantry.
- **Back up and restore data:** download a backup file and import it later.

Household profiles, pantry items, shopping lists, and saved recipes are stored on your device. The pantry, shopping list, and recipe book are shared between profiles; the selected profile controls recipe preferences and serving sizes.

After the app has loaded and saved its offline files, core local features can work without an internet connection. Searching for new recipes, AI generation, and online product lookup require an internet connection. Camera scanning also depends on browser permission and camera availability.

## Start the app on your computer

### 1. What you need

- The SmartPantry project folder on your computer.
- **Node.js 22 or newer**, which is the program used to start the app.

#### Install Node.js on Windows

1. Open the [official Node.js download page](https://nodejs.org/en/download).
2. Select **Windows** and a version marked **LTS** (Long-Term Support), with version number **22 or higher**.
3. Download the **Windows Installer (`.msi`)** for your computer. Most Windows PCs use **x64**; choose **ARM64** if your computer uses an ARM processor. Check under **Settings → System → About → System type** if unsure.
4. Open the downloaded file and follow the installer, keeping the default options, including adding Node.js to `PATH` so terminal commands can find it.
5. Close and reopen any terminal windows after installation.

#### Install Node.js on macOS

1. Open the [official Node.js download page](https://nodejs.org/en/download).
2. Select **macOS** and an **LTS** version numbered **22 or higher**.
3. Download the **macOS Installer (`.pkg`)**.
4. Open the downloaded file and follow the installation steps.
5. Close and reopen any terminal windows after installation.

#### Install Node.js on Linux

These steps use **nvm**, a tool that installs Node.js for your user account. They assume the Bash shell and `curl` are available. See the [nvm installation guide](https://github.com/nvm-sh/nvm#installing-and-updating) for other shell setups.

1. Open **Terminal** from your applications menu. On Ubuntu, you can also press **Ctrl+Alt+T**.
2. Install nvm by copying this command into the terminal and pressing **Enter**:

```bash
curl -o- https://raw.githubusercontent.com/nvm-sh/nvm/v0.41.0/install.sh | bash
```

3. Load nvm into the current terminal:

```bash
. "$HOME/.nvm/nvm.sh"
```

4. Install Node.js 22 and make it the default for new terminals:

```bash
nvm install 22
nvm alias default 22
```

If the first command reports that `curl` is missing, install it using your Linux distribution's software manager, then retry.

#### Check the installation on any operating system

Open a terminal as described below, then run:

```bash
node --version
```

The result should start with `v22.` or a higher major version, such as `v24.`. If it says the command was not found or is not recognized, close and reopen the terminal. If the problem continues, repeat the installation steps for your operating system.

### 2. Open a terminal in the project folder

The **main project folder** is the folder containing this README, `server.js`, and `package.json`.

If you haven't already you can get the project folder by running
```git clone https://github.com/ElRodinhas/TAES.git```

Use the instructions for your operating system. Replace the username and folder location in the examples with the actual location of your project. The command `cd` means “change folder”; quotation marks allow folder names to contain spaces.

#### Windows

1. Open **File Explorer** and find the project folder. Copy its location from the address bar.
2. Open the **Start** menu, search for **Command Prompt**, and open it.
3. Type `cd /d` followed by the folder location in quotation marks, for example:

```bat
cd /d "C:\Users\YourName\Documents\TAES"
```

The `/d` option also switches drives if the project is on another drive, such as `D:`. These instructions use Command Prompt; in PowerShell, use `cd` without `/d`.

#### macOS

1. Find the project folder in **Finder**. Select it and press **Option+Command+C** to copy its location.
2. Press **Command+Space**, type **Terminal**, and press **Enter**.
3. Type `cd` followed by the copied location in quotation marks, for example:

```bash
cd "/Users/yourname/Documents/TAES"
```

#### Linux

1. Find the project folder in your file manager. On many desktops, you can right-click inside it and choose **Open in Terminal**.
2. If that option is unavailable, open **Terminal** from your applications menu and type `cd` followed by the project's location in quotation marks, for example:

```bash
cd "/home/yourname/Documents/TAES"
```

#### If you use Visual Studio Code

On any operating system, you can instead open the project folder in Visual Studio Code and choose **Terminal → New Terminal**. The terminal normally opens in that folder.

Once the terminal is in the main project folder, continue with the same startup command below on Windows, macOS, or Linux.

### 3. Start SmartPantry

Type this command and press **Enter**:

```bash
node server.js
```

You do not need to install additional project packages to start the app. Leave the terminal open while using SmartPantry.

### 4. Open the app

Open your browser and enter **http://localhost:8000/** in the address bar. This address opens the app running on your own computer.

On your first visit, create a household profile and enter the required number of servings. On later visits, the app uses your saved profile. Use the navigation menu to open the pantry, scanner, recipes, saved recipes, or shopping list.

To stop the app, return to the terminal and press **Ctrl+C**.

## Set up online recipe features

You can start the app and use its local features before configuring online recipe services.

The project uses **Spoonacular** for recipe discovery and **Google Gemini** for AI recipe generation. An **API key** is an access code that lets the app use one of these services.

1. In the main project folder, make a copy of `.env.example` and name the copy `.env`. Files whose names start with a dot may be hidden in your file manager.
2. Open `.env` in a text editor.
3. Get your keys from [Google AI Studio](https://aistudio.google.com/apikey) and [Spoonacular](https://spoonacular.com/food-api/console).
4. Replace the example values below with your own keys, keeping the names before `=` unchanged:

```dotenv
GEMINI_API_KEY=your_actual_key
SPOONACULAR_API_KEY=your_actual_key
```

5. Save the file. If the app is already running, press **Ctrl+C** in its terminal, then run `node server.js` again.

You only need to configure the keys once, unless they change. Keep `.env` private: do not share it or place it inside `PWA/`. The example file, `.env.example`, is safe to share because it contains no credentials.

## Open the app on a phone

The phone needs a secure web address to reach the app on your computer. The `cloudflared` tool creates a temporary address for this purpose. Install it first using the commands under [Install the phone-access tool](#install-the-phone-access-tool).

### 1. Keep the app running on your computer

Follow the computer instructions above and confirm **http://localhost:8000/** opens successfully. Leave that terminal open.

### 2. Open a second terminal

In a second terminal window, run:

```bash
cloudflared tunnel --url http://localhost:8000
```

The command connects the app running at `http://localhost:8000` to a temporary public address. After a few seconds, it prints a link like `https://random-words.trycloudflare.com`. Leave both terminals open.

### 3. Open the temporary link on your phone

Copy the `https://...trycloudflare.com` link into your phone's browser. The phone can use mobile data or Wi-Fi. The school's network is excluded from the project's phone-testing instructions.

To add SmartPantry to your home screen, open the browser's menu or sharing options and choose **Add to Home Screen** or **Install app**, if offered.

Anyone with the temporary link can reach the app while the connection is running. When finished, press **Ctrl+C** in both terminals.

## If something does not work

- **The app does not open:** check that the terminal running `node server.js` is still open and that you entered `http://localhost:8000/` correctly.
- **The phone link stops working:** restarting `cloudflared` creates a new address. Copy the new link to your phone.
- **Recent changes do not appear:** try opening the app in a private browser tab. Be careful when clearing site data: it also removes the SmartPantry data stored in that browser.
- **Your phone shows different data:** browser data is stored separately for each web address. A new temporary phone link starts with separate data; it does not automatically copy the pantry from your computer or a previous link.


## Project structure

- `PWA/`: browser pages, scripts, styles and offline assets, including recipe generation and local saving.
- `PWA/js/household/`: onboarding, profile management and the shared profile selector.
- `PWA/js/pantry/`: pantry inventory display and editing.
- `PWA/js/scanner/`: product entry, camera scanning and barcode validation.
- `PWA/js/recipes/`: recipe discovery, generation, saved recipes and cooking tools.
- `PWA/js/shopping-list/`: shopping-list management and pantry transfers.
- `PWA/js/backup/`: application-state import and export (`import-export.js`).
- `PWA/js/shared/`: navigation, date and ingredient-unit helpers used across features.
- `PWA/tests/`: Node tests and the explicitly invoked live recipe experiment.
- `server.js`: serves only `PWA/`, provides the browser's Spoonacular key through `/api/config`, and forwards `/api/generate-recipe` to Gemini. The root `.env` stays private, and hidden files and escaping symlinks are rejected for GET/HEAD.
- `server/`: HTTP handling, Gemini integration, validation and shared server constants.
- `Katalon/`: Gherkin acceptance scenarios, Groovy steps and browser runners.

### Run the Node tests

From the main project folder, run:

```bash
node --test PWA/tests/*.test.js
```

This runs the automated Node tests. Browser acceptance tests are maintained separately in `Katalon/` and run through Katalon Studio. Passing Node tests does not establish that the Katalon scenarios pass.

### Server and recipe configuration

- `npm start` starts the app using the same command as `node server.js`.
- `node server.js --port 8001` uses port 8001 instead of 8000. Open `http://localhost:8001/`, update `appBaseUrl` in the Katalon execution profile, and change the phone tunnel command to match if needed.
- Use the Node server for AI generation. A plain static server cannot forward Gemini requests.
- The optional `GEMINI_MODEL` setting selects another accessible structured-output model. Confirm free-tier availability in your own Google project. The app does not enable billing or automatically switch models. A missing or invalid key, or an inaccessible model, produces a configuration message.
- Serve `PWA/` as the website root so paths such as `./js/household/app.js` resolve correctly. The application server does this automatically.
- The service worker caches app files separately from application data. Account for cached files when testing updates and offline behavior.

### Install the phone-access tool

Install [`cloudflared`](https://developers.cloudflare.com/cloudflare-one/connections/connect-networks/downloads/) using the command for your operating system. These commands require the indicated package manager to be installed already; otherwise, use the linked download instructions.

```bash
# Arch Linux, using pacman
sudo pacman -S cloudflared

# macOS, using Homebrew
brew install cloudflared

# Windows, using winget
winget install Cloudflare.cloudflared
```
