@echo off
echo ========================================
echo   EVOLIO - UserService Backend
echo ========================================
echo.
echo Verification des prerequis...
echo.

REM Verifier Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERREUR] Java n'est pas installe ou n'est pas dans le PATH
    pause
    exit /b 1
)
echo [OK] Java est installe

REM Verifier Maven
mvn -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERREUR] Maven n'est pas installe ou n'est pas dans le PATH
    pause
    exit /b 1
)
echo [OK] Maven est installe

echo.
echo ========================================
echo   Demarrage du backend...
echo ========================================
echo.
echo Le backend va demarrer sur : http://localhost:8081
echo.
echo IMPORTANT :
echo 1. Assurez-vous que MySQL est demarre dans XAMPP
echo 2. Ouvrez XAMPP Control Panel et demarrez MySQL
echo 3. Demarrez Keycloak : docker compose up -d --wait (dossier Backend\keycloak)
echo 4. Attendez que le message "Started UserServiceApplication" s'affiche
echo.
echo Appuyez sur une touche pour continuer...
pause >nul

echo.
echo Demarrage en cours...
echo.

mvn spring-boot:run

echo.
echo Le backend s'est arrete.
pause
