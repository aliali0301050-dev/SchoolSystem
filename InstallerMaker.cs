using System;
using System.IO;
using System.IO.Compression;
using System.Drawing;
using System.Windows.Forms;
using System.Diagnostics;
using System.Reflection;
using System.Net;
using System.Text;
using System.Threading.Tasks;
using Microsoft.Win32;

namespace SchoolSystemInstaller
{
    static class Program
    {
        [STAThread]
        static void Main()
        {
            ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12 | SecurityProtocolType.Tls11 | SecurityProtocolType.Tls;
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new InstallerForm());
        }
    }

    public class InstallerForm : Form
    {
        private Label langLabel;
        private ComboBox langComboBox;
        private Label titleLabel;
        private Label descLabel;
        private Label pathLabel;
        private TextBox pathTextBox;
        private Button browseButton;
        private CheckBox desktopShortcutCheckBox;
        private CheckBox launchCheckBox;
        private ProgressBar progressBar;
        private Label statusLabel;
        private Button installButton;
        private Button cancelButton;

        private const string GITHUB_DOWNLOAD_URL = "https://github.com/aliali0301050-dev/SchoolSystem/releases/download/v1.0.0/SchoolSystem_Portable.zip";
        private string currentLangCode = "ar";

        public InstallerForm()
        {
            InitializeComponent();
        }

        private void InitializeComponent()
        {
            this.Text = "إعداد تثبيت نظام إدارة المدرسة - SchoolSystem Setup";
            this.Size = new Size(540, 440);
            this.StartPosition = FormStartPosition.CenterScreen;
            this.FormBorderStyle = FormBorderStyle.FixedDialog;
            this.MaximizeBox = false;
            this.RightToLeft = RightToLeft.Yes;
            this.RightToLeftLayout = true;
            this.BackColor = Color.FromArgb(248, 249, 250);

            try
            {
                string iconPath = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "app", "src", "main", "resources", "images", "app-icon.ico");
                if (File.Exists(iconPath))
                {
                    this.Icon = new Icon(iconPath);
                }
            }
            catch {}

            // Language Picker Header
            langLabel = new Label() {
                Text = "لغة التثبيت / Language:",
                Font = new Font("Segoe UI", 9, FontStyle.Bold),
                Location = new Point(20, 15),
                AutoSize = true,
                ForeColor = Color.FromArgb(70, 80, 95)
            };

            langComboBox = new ComboBox() {
                DropDownStyle = ComboBoxStyle.DropDownList,
                Location = new Point(170, 12),
                Size = new Size(180, 26),
                Font = new Font("Segoe UI", 9)
            };
            langComboBox.Items.Add("العربية (Arabic)");
            langComboBox.Items.Add("English");
            langComboBox.Items.Add("فارسی (Persian)");
            langComboBox.Items.Add("Türkçe (Turkish)");
            langComboBox.Items.Add("کوردی (Kurdish)");
            langComboBox.Items.Add("Français (French)");
            langComboBox.Items.Add("Deutsch (German)");
            langComboBox.Items.Add("Español (Spanish)");
            langComboBox.SelectedIndex = 0;
            langComboBox.SelectedIndexChanged += LangComboBox_SelectedIndexChanged;

            titleLabel = new Label() {
                Font = new Font("Segoe UI", 12, FontStyle.Bold),
                Location = new Point(20, 50),
                AutoSize = true,
                ForeColor = Color.FromArgb(30, 58, 138)
            };

            descLabel = new Label() {
                Font = new Font("Segoe UI", 9, FontStyle.Regular),
                Location = new Point(20, 80),
                AutoSize = true,
                ForeColor = Color.FromArgb(75, 85, 99)
            };

            pathLabel = new Label() {
                Font = new Font("Segoe UI", 9, FontStyle.Bold),
                Location = new Point(20, 120),
                AutoSize = true
            };

            string defaultPath = @"C:\SchoolSystem";
            pathTextBox = new TextBox() {
                Text = defaultPath,
                Location = new Point(20, 143),
                Size = new Size(370, 26),
                Font = new Font("Segoe UI", 9)
            };

            browseButton = new Button() {
                Location = new Point(400, 141),
                Size = new Size(95, 28),
                Font = new Font("Segoe UI", 9)
            };
            browseButton.Click += (s, e) => {
                using (FolderBrowserDialog fbd = new FolderBrowserDialog()) {
                    if (fbd.ShowDialog() == DialogResult.OK) {
                        pathTextBox.Text = Path.Combine(fbd.SelectedPath, "SchoolSystem");
                    }
                }
            };

            desktopShortcutCheckBox = new CheckBox() {
                Checked = true,
                Location = new Point(20, 185),
                AutoSize = true,
                Font = new Font("Segoe UI", 9)
            };

            launchCheckBox = new CheckBox() {
                Checked = true,
                Location = new Point(20, 213),
                AutoSize = true,
                Font = new Font("Segoe UI", 9)
            };

            statusLabel = new Label() {
                Font = new Font("Segoe UI", 8.5f, FontStyle.Italic),
                Location = new Point(20, 247),
                Size = new Size(475, 20),
                ForeColor = Color.FromArgb(100, 116, 139)
            };

            progressBar = new ProgressBar() {
                Location = new Point(20, 270),
                Size = new Size(475, 22),
                Visible = false
            };

            installButton = new Button() {
                Location = new Point(375, 335),
                Size = new Size(120, 38),
                BackColor = Color.FromArgb(29, 78, 216),
                ForeColor = Color.White,
                FlatStyle = FlatStyle.Flat,
                Font = new Font("Segoe UI", 10, FontStyle.Bold)
            };
            installButton.FlatAppearance.BorderSize = 0;
            installButton.Click += InstallButton_Click;

            cancelButton = new Button() {
                Location = new Point(245, 335),
                Size = new Size(110, 38),
                Font = new Font("Segoe UI", 9)
            };
            cancelButton.Click += (s, e) => { this.Close(); };

            this.Controls.Add(langLabel);
            this.Controls.Add(langComboBox);
            this.Controls.Add(titleLabel);
            this.Controls.Add(descLabel);
            this.Controls.Add(pathLabel);
            this.Controls.Add(pathTextBox);
            this.Controls.Add(browseButton);
            this.Controls.Add(desktopShortcutCheckBox);
            this.Controls.Add(launchCheckBox);
            this.Controls.Add(statusLabel);
            this.Controls.Add(progressBar);
            this.Controls.Add(installButton);
            this.Controls.Add(cancelButton);

            ApplyLanguageStrings("ar");
        }

        private void LangComboBox_SelectedIndexChanged(object sender, EventArgs e)
        {
            switch (langComboBox.SelectedIndex)
            {
                case 0: currentLangCode = "ar"; break;
                case 1: currentLangCode = "en"; break;
                case 2: currentLangCode = "fa"; break;
                case 3: currentLangCode = "tr"; break;
                case 4: currentLangCode = "ku"; break;
                case 5: currentLangCode = "fr"; break;
                case 6: currentLangCode = "de"; break;
                case 7: currentLangCode = "es"; break;
                default: currentLangCode = "ar"; break;
            }
            ApplyLanguageStrings(currentLangCode);
        }

        private void ApplyLanguageStrings(string code)
        {
            bool isRtl = (code == "ar" || code == "fa" || code == "ku");
            this.RightToLeft = isRtl ? RightToLeft.Yes : RightToLeft.No;
            this.RightToLeftLayout = isRtl;

            switch (code)
            {
                case "en":
                    this.Text = "SchoolSystem Setup";
                    titleLabel.Text = "Welcome to SchoolSystem Installer";
                    descLabel.Text = "The application and shortcuts will be configured on your PC.";
                    pathLabel.Text = "Recommended installation directory:";
                    browseButton.Text = "Browse...";
                    desktopShortcutCheckBox.Text = "Create Desktop Shortcut";
                    launchCheckBox.Text = "Launch application after installation";
                    statusLabel.Text = "Ready to install...";
                    installButton.Text = "Install Now";
                    cancelButton.Text = "Cancel";
                    break;
                case "fa":
                    this.Text = "راه‌اندازی سیستم مدیریت مدرسه";
                    titleLabel.Text = "به برنامه نصب سیستم مدیریت مدرسه خوش آمدید";
                    descLabel.Text = "برنامه و میانبرهای لازم روی سیستم شما تنظیم می‌شوند.";
                    pathLabel.Text = "مسیر پیشنهادی نصب برنامه:";
                    browseButton.Text = "انتخاب...";
                    desktopShortcutCheckBox.Text = "ایجاد میانبر روی دسکتاپ";
                    launchCheckBox.Text = "اجرای برنامه پس از اتمام نصب";
                    statusLabel.Text = "آماده نصب...";
                    installButton.Text = "نصب کنید";
                    cancelButton.Text = "انصراف";
                    break;
                case "tr":
                    this.Text = "Okul Yönetim Sistemi Kurulumu";
                    titleLabel.Text = "Okul Yönetim Sistemi Kurulumuna Hoş Geldiniz";
                    descLabel.Text = "Uygulama ve kısayollar bilgisayarınıza kurulacaktır.";
                    pathLabel.Text = "Önerilen kurulum dizini:";
                    browseButton.Text = "Gözat...";
                    desktopShortcutCheckBox.Text = "Masaüstü kısayolu oluştur";
                    launchCheckBox.Text = "Kurulumdan sonra uygulamayı başlat";
                    statusLabel.Text = "Kuruluma hazır...";
                    installButton.Text = "Şimdi Kur";
                    cancelButton.Text = "İptal";
                    break;
                case "ku":
                    this.Text = "دامەزراندنی سیستەمی بەڕێوەبردنی قوتابخانە";
                    titleLabel.Text = "بەخێربێن بۆ بەرنامەی دامەزراندنی سیستەم";
                    descLabel.Text = "بەرنامەکە و کورتەبڕەکان لەسەر کۆمپیوتەرەکەت دادەمەزرێن.";
                    pathLabel.Text = "شوێنی پێشنیارکراو بۆ دامەزراندن:";
                    browseButton.Text = "گەڕان...";
                    desktopShortcutCheckBox.Text = "دروستکردنی کورتەبڕ لەسەر شاشە";
                    launchCheckBox.Text = "دەستپێکردنی بەرنامە دوای دامەزراندن";
                    statusLabel.Text = "ئامادەیە بۆ دامەزراندن...";
                    installButton.Text = "ئێستا دابمەزرێنە";
                    cancelButton.Text = "هەڵوەشاندنەوە";
                    break;
                case "fr":
                    this.Text = "Installation de SchoolSystem";
                    titleLabel.Text = "Bienvenue dans l'assistant d'installation";
                    descLabel.Text = "L'application et les raccourcis seront configurés sur votre PC.";
                    pathLabel.Text = "Repertoire d'installation recommande:";
                    browseButton.Text = "Parcourir...";
                    desktopShortcutCheckBox.Text = "Creer un raccourci sur le bureau";
                    launchCheckBox.Text = "Lancer l'application apres l'installation";
                    statusLabel.Text = "Pret a installer...";
                    installButton.Text = "Installer";
                    cancelButton.Text = "Annuler";
                    break;
                case "de":
                    this.Text = "SchoolSystem Setup";
                    titleLabel.Text = "Willkommen beim Schul-Setup-Assistenten";
                    descLabel.Text = "Die Anwendung und Verknuepfungen werden eingerichtet.";
                    pathLabel.Text = "Empfohlenes Installationsverzeichnis:";
                    browseButton.Text = "Durchsuchen...";
                    desktopShortcutCheckBox.Text = "Desktop-Verknuepfung erstellen";
                    launchCheckBox.Text = "Anwendung nach Installation starten";
                    statusLabel.Text = "Bereit zur Installation...";
                    installButton.Text = "Jetzt installieren";
                    cancelButton.Text = "Abbrechen";
                    break;
                case "es":
                    this.Text = "Instalador de SchoolSystem";
                    titleLabel.Text = "Bienvenido al Asistente de Instalacion";
                    descLabel.Text = "La aplicacion y accesos directos se configuraran en su PC.";
                    pathLabel.Text = "Directorio de instalacion recomendado:";
                    browseButton.Text = "Examinar...";
                    desktopShortcutCheckBox.Text = "Crear acceso directo en el escritorio";
                    launchCheckBox.Text = "Iniciar aplicacion al finalizar la instalacion";
                    statusLabel.Text = "Listo para instalar...";
                    installButton.Text = "Instalar Ahora";
                    cancelButton.Text = "Cancelar";
                    break;
                default: // ar
                    this.Text = "إعداد تثبيت نظام إدارة المدرسة - SchoolSystem Setup";
                    titleLabel.Text = "مرحباً بك في أداة تثبيت نظام إدارة المدرسة";
                    descLabel.Text = "سيتم تثبيت التطبيق وإعداد الاختصارات والتحديثات التلقائية على جهازك.";
                    pathLabel.Text = "مسار التثبيت الموصى به (بعيداً عن ملفات النظام):";
                    browseButton.Text = "تصفح...";
                    desktopShortcutCheckBox.Text = "إنشاء اختصار على سطح المكتب (Desktop Shortcut)";
                    launchCheckBox.Text = "تشغيل التطبيق فور انتهاء التثبيت";
                    statusLabel.Text = "جاهز للتثبيت...";
                    installButton.Text = "تثبيت الآن";
                    cancelButton.Text = "إلغاء";
                    break;
            }
        }

        private async void InstallButton_Click(object sender, EventArgs e)
        {
            string installPath = pathTextBox.Text.Trim();
            if (string.IsNullOrEmpty(installPath)) return;

            installButton.Enabled = false;
            cancelButton.Enabled = false;
            browseButton.Enabled = false;
            langComboBox.Enabled = false;
            progressBar.Visible = true;
            progressBar.Value = 0;

            try
            {
                string targetZip = Path.Combine(Path.GetTempPath(), "SchoolSystem_InstallPayload.zip");

                // Step 1: Try dynamic embedded resource
                string zipResourceName = null;
                foreach (string resName in Assembly.GetExecutingAssembly().GetManifestResourceNames())
                {
                    if (resName.EndsWith(".zip", StringComparison.OrdinalIgnoreCase) || resName.Contains("Payload") || resName.Contains("Portable"))
                    {
                        zipResourceName = resName;
                        break;
                    }
                }

                bool hasResource = false;
                if (!string.IsNullOrEmpty(zipResourceName))
                {
                    statusLabel.Text = GetStatusExtracting(currentLangCode);
                    using (Stream resourceStream = Assembly.GetExecutingAssembly().GetManifestResourceStream(zipResourceName))
                    {
                        if (resourceStream != null)
                        {
                            using (FileStream fs = File.Create(targetZip))
                            {
                                resourceStream.CopyTo(fs);
                            }
                            hasResource = true;
                        }
                    }
                }

                // Step 2: Try local file if embedded resource is not found
                if (!hasResource)
                {
                    string localZip = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "SchoolSystem_Portable.zip");
                    if (!File.Exists(localZip))
                    {
                        localZip = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Desktop), "SchoolSystem_Portable.zip");
                    }

                    if (File.Exists(localZip))
                    {
                        statusLabel.Text = GetStatusLocalPayload(currentLangCode);
                        File.Copy(localZip, targetZip, true);
                        hasResource = true;
                    }
                }

                // Step 3: Download directly from GitHub Release if not found locally or embedded
                if (!hasResource)
                {
                    statusLabel.Text = GetStatusDownloading(currentLangCode);
                    progressBar.Style = ProgressBarStyle.Blocks;

                    try
                    {
                        IProgress<int> progressReport = new Progress<int>(percent => {
                            progressBar.Value = Math.Min(100, Math.Max(0, percent));
                            statusLabel.Text = string.Format(GetStatusDownloadingPercent(currentLangCode), percent);
                        });

                        await DownloadFromGitHubAsync(GITHUB_DOWNLOAD_URL, targetZip, progressReport);
                        hasResource = File.Exists(targetZip);
                    }
                    catch (Exception dlEx)
                    {
                        DialogResult pickRes = MessageBox.Show(
                            GetGitHubErrorPrompt(currentLangCode, dlEx.Message),
                            GetNoticeTitle(currentLangCode),
                            MessageBoxButtons.YesNo,
                            MessageBoxIcon.Warning,
                            MessageBoxDefaultButton.Button1,
                            currentLangCode == "ar" || currentLangCode == "fa" || currentLangCode == "ku"
                                ? MessageBoxOptions.RightAlign | MessageBoxOptions.RtlReading
                                : (MessageBoxOptions)0
                        );

                        if (pickRes == DialogResult.Yes)
                        {
                            using (OpenFileDialog ofd = new OpenFileDialog() { Filter = "Zip Archives (*.zip)|*.zip", Title = "SchoolSystem_Portable.zip" })
                            {
                                if (ofd.ShowDialog() == DialogResult.OK)
                                {
                                    File.Copy(ofd.FileName, targetZip, true);
                                    hasResource = true;
                                }
                            }
                        }
                    }
                }

                if (!hasResource || !File.Exists(targetZip))
                {
                    throw new FileNotFoundException("لم يتم العثور على حزمة التثبيت المحلية أو تنزيلها من GitHub.");
                }

                // Step 4: Extract payload into destination
                statusLabel.Text = GetStatusInstallingFiles(currentLangCode);
                progressBar.Style = ProgressBarStyle.Marquee;

                await Task.Run(() =>
                {
                    // Kill any active SchoolSystem process before overwrite
                    foreach (var proc in Process.GetProcessesByName("SchoolSystem"))
                    {
                        try { proc.Kill(); proc.WaitForExit(2000); } catch {}
                    }

                    if (Directory.Exists(installPath))
                    {
                        try
                        {
                            foreach (var f in Directory.GetFiles(installPath, "*", SearchOption.AllDirectories))
                            {
                                try { File.SetAttributes(f, FileAttributes.Normal); } catch {}
                            }
                            Directory.Delete(installPath, true);
                        }
                        catch {}
                    }
                    Directory.CreateDirectory(installPath);

                    ZipFile.ExtractToDirectory(targetZip, installPath);
                    try { File.Delete(targetZip); } catch {}

                    foreach (var f in Directory.GetFiles(installPath, "*.exe", SearchOption.AllDirectories))
                    {
                        try { File.SetAttributes(f, FileAttributes.Normal); } catch {}
                    }

                    // Save selected language into settings.json in install directory and %LOCALAPPDATA%\SchoolSystem\data\settings.json
                    SaveInitialAppSettings(installPath, currentLangCode);

                    // Create Desktop Shortcut
                    if (desktopShortcutCheckBox.Checked)
                    {
                        string desktopPath = Environment.GetFolderPath(Environment.SpecialFolder.Desktop);
                        SafeCreateShortcut(
                            Path.Combine(desktopPath, "SchoolSystem.lnk"),
                            Path.Combine(installPath, "SchoolSystem.exe"),
                            installPath,
                            "SchoolSystem"
                        );
                    }

                    // Create Start Menu Shortcuts
                    string startMenuFolder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), "SchoolSystem");
                    try { Directory.CreateDirectory(startMenuFolder); } catch {}
                    SafeCreateShortcut(
                        Path.Combine(startMenuFolder, "SchoolSystem.lnk"),
                        Path.Combine(installPath, "SchoolSystem.exe"),
                        installPath,
                        "SchoolSystem"
                    );
                    SafeCreateShortcut(
                        Path.Combine(startMenuFolder, "Uninstall.lnk"),
                        Path.Combine(installPath, "Uninstall.exe"),
                        installPath,
                        "Uninstall SchoolSystem"
                    );

                    // Register Control Panel Add/Remove Programs
                    try
                    {
                        using (RegistryKey key = Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\Uninstall\SchoolSystem"))
                        {
                            if (key != null)
                            {
                                key.SetValue("DisplayName", "SchoolSystem");
                                key.SetValue("ApplicationVersion", "1.0.1");
                                key.SetValue("Publisher", "SchoolSystem");
                                key.SetValue("DisplayIcon", Path.Combine(installPath, "SchoolSystem.exe"));
                                key.SetValue("UninstallString", "\"" + Path.Combine(installPath, "Uninstall.exe") + "\"");
                                key.SetValue("InstallLocation", installPath);
                            }
                        }
                    }
                    catch {}
                });

                progressBar.Style = ProgressBarStyle.Blocks;
                progressBar.Value = 100;
                statusLabel.Text = GetSuccessTitle(currentLangCode);
                MessageBox.Show(GetSuccessMessage(currentLangCode, installPath), GetSuccessTitle(currentLangCode), MessageBoxButtons.OK, MessageBoxIcon.Information);

                if (launchCheckBox.Checked)
                {
                    string exePath = Path.Combine(installPath, "SchoolSystem.exe");
                    if (File.Exists(exePath))
                    {
                        Process.Start(new ProcessStartInfo(exePath) { WorkingDirectory = installPath });
                    }
                }

                this.Close();
            }
            catch (Exception ex)
            {
                MessageBox.Show("Error / خطأ: " + ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
                installButton.Enabled = true;
                cancelButton.Enabled = true;
                browseButton.Enabled = true;
                langComboBox.Enabled = true;
                progressBar.Visible = false;
                statusLabel.Text = "Failed / فشل التثبيت.";
            }
        }

        private void SaveInitialAppSettings(string installPath, string langCode)
        {
            try
            {
                string json = "{\n  \"language\": \"" + langCode + "\"\n}";

                // 1. Save in installPath/data/settings.json
                string dataDir = Path.Combine(installPath, "data");
                Directory.CreateDirectory(dataDir);
                File.WriteAllText(Path.Combine(dataDir, "settings.json"), json, Encoding.UTF8);

                // 2. Save in %LOCALAPPDATA%\SchoolSystem\data\settings.json
                string localAppData = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
                if (!string.IsNullOrEmpty(localAppData))
                {
                    string appDataDir = Path.Combine(localAppData, "SchoolSystem", "data");
                    Directory.CreateDirectory(appDataDir);
                    File.WriteAllText(Path.Combine(appDataDir, "settings.json"), json, Encoding.UTF8);
                }
            }
            catch {}
        }

        private async Task DownloadFromGitHubAsync(string url, string destPath, IProgress<int> progress)
        {
            var request = (HttpWebRequest)WebRequest.Create(url);
            request.UserAgent = "SchoolSystem-Setup/1.0";
            request.AllowAutoRedirect = true;
            request.Timeout = 15000;

            using (var response = (HttpWebResponse)await request.GetResponseAsync())
            using (var responseStream = response.GetResponseStream())
            using (var fileStream = new FileStream(destPath, FileMode.Create, FileAccess.Write, FileShare.None))
            {
                long totalBytes = response.ContentLength;
                byte[] buffer = new byte[16384];
                long totalRead = 0;
                int bytesRead;

                while ((bytesRead = await responseStream.ReadAsync(buffer, 0, buffer.Length)) > 0)
                {
                    await fileStream.WriteAsync(buffer, 0, bytesRead);
                    totalRead += bytesRead;
                    if (totalBytes > 0)
                    {
                        int percent = (int)((totalRead * 100) / totalBytes);
                        if (progress != null) progress.Report(percent);
                    }
                }
            }
        }

        private void SafeCreateShortcut(string shortcutPath, string targetExePath, string workingDir, string description = "")
        {
            try
            {
                Type shellType = Type.GetTypeFromProgID("WScript.Shell");
                if (shellType == null) return;
                dynamic shell = Activator.CreateInstance(shellType);
                dynamic shortcut = shell.CreateShortcut(shortcutPath);
                shortcut.TargetPath = targetExePath;
                shortcut.WorkingDirectory = workingDir;
                shortcut.IconLocation = targetExePath + ",0";
                if (!string.IsNullOrEmpty(description))
                {
                    shortcut.Description = description;
                }
                shortcut.Save();
            }
            catch {}
        }

        private string GetStatusExtracting(string code)
        {
            switch (code)
            {
                case "en": return "Extracting embedded installation payload...";
                case "fa": return "در حال استخراج بسته نصب...";
                case "tr": return "Gömülü kurulum paketi çıkarılıyor...";
                case "ku": return "دەرهێنانی بەستەی دامەزراندن...";
                case "fr": return "Extraction du paquet d'installation...";
                case "de": return "Entpacken des Installationspakets...";
                case "es": return "Extrayendo paquete de instalacion...";
                default: return "جاري استخراج حزمة التثبيت المدمجة...";
            }
        }

        private string GetStatusLocalPayload(string code)
        {
            switch (code)
            {
                case "en": return "Using local installation payload...";
                case "fa": return "استفاده از فایل محلی...";
                case "tr": return "Yerel paket kullanılıyor...";
                case "ku": return "بەکارهێنانی پەڕگەی ناوخۆیی...";
                case "fr": return "Utilisation du paquet local...";
                case "de": return "Lokales Paket wird verwendet...";
                case "es": return "Usando paquete local...";
                default: return "جاري استخدام الملف المحمول المحلي...";
            }
        }

        private string GetStatusDownloading(string code)
        {
            switch (code)
            {
                case "en": return "Downloading latest release from GitHub...";
                case "fa": return "در حال دانلود جدیدترین نسخه از GitHub...";
                case "tr": return "GitHub'dan son sürüm indiriliyor...";
                case "ku": return "داگرتنی دوایین وەشانی GitHub...";
                case "fr": return "Telechargement depuis GitHub...";
                case "de": return "Herunterladen von GitHub...";
                case "es": return "Descargando desde GitHub...";
                default: return "جاري تنزيل أحدث حزمة مباشرة من GitHub...";
            }
        }

        private string GetStatusDownloadingPercent(string code)
        {
            switch (code)
            {
                case "en": return "Downloading package from GitHub ({0}%)...";
                case "fa": return "در حال دانلود ({0}%)...";
                case "tr": return "Paket indiriliyor ({0}%)...";
                case "ku": return "داگرتن ({0}%)...";
                case "fr": return "Telechargement ({0}%)...";
                case "de": return "Herunterladen ({0}%)...";
                case "es": return "Descargando ({0}%)...";
                default: return "جاري تنزيل حزمة النظام من GitHub ({0}%)...";
            }
        }

        private string GetStatusInstallingFiles(string code)
        {
            switch (code)
            {
                case "en": return "Installing application files...";
                case "fa": return "در حال نصب فایل‌های برنامه...";
                case "tr": return "Uygulama dosyaları kuruluyor...";
                case "ku": return "دامەزراندنی پەڕگەکانی بەرنامە...";
                case "fr": return "Installation des fichiers...";
                case "de": return "Dateien werden installiert...";
                case "es": return "Instalando archivos...";
                default: return "جاري تثبيت ملفات التطبيق والمكونات...";
            }
        }

        private string GetSuccessTitle(string code)
        {
            switch (code)
            {
                case "en": return "Installation Complete";
                case "fa": return "نصب با موفقیت انجام شد";
                case "tr": return "Kurulum Tamamlandı";
                case "ku": return "دامەزراندن تەواو بوو";
                case "fr": return "Installation Terminee";
                case "de": return "Installation abgeschlossen";
                case "es": return "Instalacion Completada";
                default: return "تم التثبيت بنجاح";
            }
        }

        private string GetSuccessMessage(string code, string path)
        {
            switch (code)
            {
                case "en": return "SchoolSystem was installed successfully in:\n" + path;
                case "fa": return "برنامه با موفقیت در این مسیر نصب شد:\n" + path;
                case "tr": return "Okul Yönetim Sistemi başarıyla kuruldu:\n" + path;
                case "ku": return "سیستەمەکە بە سەرکەوتوویی دابەزێنرا لە:\n" + path;
                case "fr": return "L'application a été installée avec succès dans:\n" + path;
                case "de": return "Die Anwendung wurde erfolgreich installiert in:\n" + path;
                case "es": return "La aplicacion se instalo correctamente en:\n" + path;
                default: return "تم تثبيت نظام إدارة المدرسة بنجاح في:\n" + path;
            }
        }

        private string GetNoticeTitle(string code)
        {
            switch (code)
            {
                case "en": return "Network Notice";
                case "fa": return "توجه شبکه";
                case "tr": return "Ağ Uyarısı";
                case "ku": return "ئاگاداری بەستەر";
                case "fr": return "Avis Reseau";
                case "de": return "Netzwerk-Hinweis";
                case "es": return "Aviso de Red";
                default: return "تنبيه الاتصال الشبكي";
            }
        }

        private string GetGitHubErrorPrompt(string code, string msg)
        {
            switch (code)
            {
                case "en": return "Could not connect to GitHub (" + msg + ").\n\nWould you like to select SchoolSystem_Portable.zip manually from your device?";
                case "fa": return "خطا در اتصال به GitHub (" + msg + ").\n\nآیا می‌خواهید فایل SchoolSystem_Portable.zip را دستی انتخاب کنید؟";
                case "tr": return "GitHub bağlantısı kurulamadı (" + msg + ").\n\nYerel SchoolSystem_Portable.zip dosyasını seçmek ister misiniz?";
                case "ku": return "نەتوانرا پەیوەندی بە GitHub بکرێت (" + msg + ").\n\nئایا دەتەوێت پەڕگەکە بە دەستی هەڵبژێریت؟";
                case "fr": return "Impossible de se connecter a GitHub (" + msg + ").\n\nVoulez-vous selectionner le fichier SchoolSystem_Portable.zip manuellement?";
                case "de": return "Verbindung zu GitHub fehlgeschlagen (" + msg + ").\n\nMoechten Sie SchoolSystem_Portable.zip manuell auswaehlen?";
                case "es": return "No se pudo conectar a GitHub (" + msg + ").\n\n¿Desea seleccionar SchoolSystem_Portable.zip manualmente?";
                default: return "تعذر الاتصال بـ GitHub لتنزيل حزمة التثبيت تلقائياً (" + msg + ").\n\nهل تريد تحديد ملف SchoolSystem_Portable.zip يدوياً من جهازك؟";
            }
        }
    }
}
