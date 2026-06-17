import React, { useState, useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import { ROUTES } from '../../config/routes';
import { useAuthStore } from '../../store/authStore';
import { 
  Activity, ShieldCheck, FileText, Heart, ChevronRight, 
  ArrowRight, CheckCircle, Star, MessageSquare, Globe, 
  Stethoscope, ShieldAlert, Sparkles, TrendingUp, HelpCircle,
  Shield, Key, Lock, Mail, Users, ArrowUpRight, Search, File, AlertTriangle,
  RotateCcw, Check, BookOpen, Clock, AlertCircle, ChevronDown, Sparkle,
  Menu, X, Laptop, Sun, Moon, Info, Eye, Download, Database, Cpu,
  FileSpreadsheet, AlertOctagon, CheckSquare, Layers, RefreshCw, BarChart2, Loader2
} from 'lucide-react';
import { Button } from '../../components/ui/button';
import { Card, CardHeader, CardTitle, CardContent, CardDescription, CardFooter } from '../../components/ui/card';
import { motion, AnimatePresence } from 'framer-motion';
import MedDisclaimer from '../../components/shared/MedDisclaimer';

// --- Local Translation Map for International Locale Support ---
const TRANSLATIONS = {
  en: {
    heroBadge: "Clinical Grounding Engine Active",
    heroTitle: "AI-Powered Medical Evaluation & Lab Diagnostics",
    heroDesc: "Evaluate clinical symptoms with AI reasoning and structure complex laboratory document panels in seconds.",
    ctaGetStarted: "Get Started Now",
    ctaSeeDemo: "Watch Live Demo",
    navFeatures: "Features",
    navHow: "How It Works",
    navDemo: "Interactive Demo",
    navBiomarkers: "Biomarkers",
    navFAQ: "FAQ",
    navReviews: "Reviews",
    featureTitle: "Integrated Diagnostics Engine",
    featureSub: "Evaluate health metrics, parse complex clinical reports, and manage personal AI health logs.",
    howTitle: "Operational Sequence",
    howSub: "Observe how MedAssist AI secure routers process diagnostic metrics through vector search databases.",
    demoTitle: "Interactive Product Simulator",
    demoSub: "Test the simulator tabs to preview symptom checks, lab report extraction, and grounded AI chat features.",
    trustTitle: "Clinical Grade Security & Compliance",
    biomarkerTitle: "Interactive Biomarker Index",
    biomarkerSub: "Reference standards for health indicators mapped directly within the patient portal dashboard."
  },
  hi: {
    heroBadge: "क्लिनिकल ग्राउंडिंग इंजन सक्रिय",
    heroTitle: "एआई-संचालित चिकित्सा मूल्यांकन और लैब निदान",
    heroDesc: "एआई तर्क के साथ नैदानिक ​​लक्षणों का मूल्यांकन करें और सेकंडों में प्रयोगशाला दस्तावेज पत्रों को संरचित करें।",
    ctaGetStarted: "प्रारंभ करें",
    ctaSeeDemo: "डेमो देखें",
    navFeatures: "विशेषताएं",
    navHow: "यह कैसे काम करता है",
    navDemo: "लाइव डेमो",
    navBiomarkers: "बायोमार्कर",
    navFAQ: "प्रश्नोत्तरी",
    navReviews: "समीक्षाएं",
    featureTitle: "एकीकृत नैदानिक ​​इंजन",
    featureSub: "स्वास्थ्य मापदंडों का मूल्यांकन करें, नैदानिक ​​​​लेआउट को पार्स करें, और व्यक्तिगत एआई स्वास्थ्य लॉग का प्रबंधन करें।",
    howTitle: "परिचालन क्रम",
    howSub: "देखें कि मेडअसिस्ट एआई कैसे नैदानिक ​​नैदानिक ​​मापदंडों को वेक्टर खोज डेटाबेस के माध्यम से भेजता है।",
    demoTitle: "इंटरैक्टिव उत्पाद सिम्युलेटर",
    demoSub: "लक्षण मूल्यांकन, लैब रिपोर्ट और एआई चैट सुविधाओं का पूर्वावलोकन करने के लिए सिम्युलेटर का परीक्षण करें।",
    trustTitle: "क्लिनिकल ग्रेड सुरक्षा और अनुपालन",
    biomarkerTitle: "इंटरैक्टिव बायोमार्कर सूचकांक",
    biomarkerSub: "रोगी पोर्टल डैशबोर्ड के भीतर सीधे मैप किए गए स्वास्थ्य संकेतकों के संदर्भ मानक।"
  },
  te: {
    heroBadge: "క్లినికల్ గ్రౌండింగ్ ఇంజిన్ యాక్టివ్‌గా ఉంది",
    heroTitle: "AI-ఆధారిత వైద్య మూల్యాంకనం & ల్యాబ్ డయాగ్నోస్టిక్స్",
    heroDesc: "క్లినికల్ లక్షణాలను AI రీజనింగ్‌తో విశ్లేషించండి మరియు సెకన్లలో ప్రయోగశాల పత్రాలను అమర్చండి.",
    ctaGetStarted: "మొదలు పెట్టండి",
    ctaSeeDemo: "డెమో చూడండి",
    navFeatures: "లక్షణాలు",
    navHow: "ఇది ఎలా పనిచేస్తుంది",
    navDemo: "లైవ్ డెమో",
    navBiomarkers: "బయోమార్కర్లు",
    navFAQ: "ప్రశ్నలు",
    navReviews: "సమీక్షలు",
    featureTitle: "సమీకృత క్లినికల్ ఇంజిన్",
    featureSub: "ఆరోగ్య మెట్రిక్‌లను విశ్లేషించండి, క్లినికల్ లేఅవుట్‌లను పార్స్ చేయండి మరియు వ్యక్తిగతీకరించిన AI ఆరోగ్య లాగ్‌లను నిర్వహించండి.",
    howTitle: "ఆపరేషనل సీక్వెన్స్",
    howSub: "మెడ్‌అసిస్ట్ AI క్లినికల్ డయాగ్నస్టిక్ మెట్రిక్‌లను వెక్టర్ సెర్చ్ డేటాబేస్ ద్వారా ఎలా రూట్ చేస్తుందో గమనించండి.",
    demoTitle: "ఇంటరాక్టిভ ప్రొడక్ట్ సిమ్యులేటర్",
    demoSub: "లక్షణాలు, ల్యాబ్ రిపోర్టులు మరియు AI చాట్ ఫీచర్లను ప్రివ్యూ చేయడానికి సిమ్యులేటర్ ట్యాబ్‌లను పరీక్షించండి.",
    trustTitle: "క్లినికల్ గ్రేడ్ భద్రత & వర్తింపు",
    biomarkerTitle: "ఇంటరాక్టివ్ బయోమార్కర్ ఇండెక్స్",
    biomarkerSub: "పేషెంట్ పోర్టల్ డాష్‌బోర్డ్ లోపల నేరుగా మ్యాప్ చేయబడిన ఆరోగ్య సూచికల సూచన ప్రమాణాలు."
  },
  es: {
    heroBadge: "Motor de Grounding Clínico Activo",
    heroTitle: "Evaluación Médica y Diagnóstico de Laboratorio por IA",
    heroDesc: "Evalúe síntomas clínicos con razonamiento de IA y structure paneles de documentos de laboratorio en segundos.",
    ctaGetStarted: "Empezar Ahora",
    ctaSeeDemo: "Ver Demo En Vivo",
    navFeatures: "Características",
    navHow: "Cómo Funciona",
    navDemo: "Demo Interactiva",
    navBiomarkers: "Biomarcadores",
    navFAQ: "Preguntas",
    navReviews: "Reseñas",
    featureTitle: "Motor de Diagnóstico Integrado",
    featureSub: "Evalúe métricas de salud, analice informes clínicos y coordine con registros de salud de IA personalizados.",
    howTitle: "Secuencia Operativa",
    howSub: "Observe cómo MedAssist AI enruta las métricas a través de bases de datos de búsqueda de vectores.",
    demoTitle: "Simulador de Producto Interactivo",
    demoSub: "Pruebe las pestañas del simulador para ver controles de síntomas, informes de laboratorio y chat.",
    trustTitle: "Seguridad y Cumplimiento de Grado Clínico",
    biomarkerTitle: "Índice de Biomarcadores Interactivo",
    biomarkerSub: "Estándares de referencia para indicadores de salud mapeados directamente en el panel del paciente."
  },
  fr: {
    heroBadge: "Moteur de Validation Clinique Actif",
    heroTitle: "Évaluation Médicale et Diagnostic de Laboratoire IA",
    heroDesc: "Évaluez les symptômes cliniques avec le raisonnement de l'IA et structurez les rapports de laboratoire en quelques secondes.",
    ctaGetStarted: "Commencer Maintenant",
    ctaSeeDemo: "Voir la Démo Live",
    navFeatures: "Fonctionnalités",
    navHow: "Comment ça marche",
    navDemo: "Démo Interactive",
    navBiomarkers: "Biomarqueurs",
    navFAQ: "FAQ",
    navReviews: "Avis",
    featureTitle: "Moteur de Diagnostic Intégré",
    featureSub: "Évaluez les mesures de santé, analysez les rapports et gérez les journaux de santé IA personnalisés.",
    howTitle: "Séquence Opérationnelle",
    howSub: "Découvrez comment MedAssist AI achemine les métriques cliniques via des bases de données de vecteurs.",
    demoTitle: "Simulateur de Produit Interactif",
    demoSub: "Testez les onglets du simulateur pour prévisualiser les symptômes, rapports de labo et chat.",
    trustTitle: "Sécurité et Conformité de Grade Clinique",
    biomarkerTitle: "Index des Biomarqueurs Interactif",
    biomarkerSub: "Normes de référence pour les indicateurs de santé intégrées directement dans le tableau de bord."
  },
  de: {
    heroBadge: "Klinische Validierungs-Engine Aktiv",
    heroTitle: "KI-gestützte medizinische Bewertung und Labordiagnostik",
    heroDesc: "Bewerten Sie klinische Symptome mit KI-Logik und strukturieren Sie Laborberichte in Sekundenschnelle.",
    ctaGetStarted: "Jetzt Starten",
    ctaSeeDemo: "Live-Demo ansehen",
    navFeatures: "Funktionen",
    navHow: "Ablauf",
    navDemo: "Interaktive Demo",
    navBiomarkers: "Biomarker",
    navFAQ: "FAQ",
    navReviews: "Bewertungen",
    featureTitle: "Integrierte Diagnose-Engine",
    featureSub: "Analysieren Sie Werte, parsen Sie Berichte und verwalten Sie persönliche KI-Gesundheitsdaten.",
    howTitle: "Funktionsablauf",
    howSub: "Sehen Sie, wie MedAssist AI klinische Diagnosemetriken über Vektordatenbanken verarbeitet.",
    demoTitle: "Interaktiver Produkt-Simulator",
    demoSub: "Testen Sie den Simulator, um Symptomchecks, Labordaten-Parsing und KI-Chats auszuprobieren.",
    trustTitle: "Sicherheit und Compliance auf klinischem Niveau",
    biomarkerTitle: "Interaktiver Biomarker-Index",
    biomarkerSub: "Referenzstandards für Gesundheitsindikatoren direkt im Patientenportal visualisiert."
  },
  ar: {
    heroBadge: "محرك التحقق السريري نشط",
    heroTitle: "التقييم الطبي وتحليل المختبرات بالذكاء الاصطناعي",
    heroDesc: "قم بتقييم الأعراض السريرية باستخدام منطق الذكاء الاصطناعي وهيكلة مستندات المختبر في ثوانٍ.",
    ctaGetStarted: "ابدأ الآن",
    ctaSeeDemo: "عرض تجريبي مباشر",
    navFeatures: "الميزات",
    navHow: "كيف يعمل",
    navDemo: "عرض تفاعلي",
    navBiomarkers: "المؤشرات الحيوية",
    navFAQ: "الأسئلة الشائعة",
    navReviews: "المراجعات",
    featureTitle: "محرك التشخيص المتكامل",
    featureSub: "تقييم المقاييس، وتحليل المخططات السريرية، وإدارة سجلات الصحة الذكية المخصصة.",
    howTitle: "التسلسل التشغيلي",
    howSub: "شاهد كيف يقوم نظام MedAssist AI بتوجيه المقاييس التشخيصية السريرية عبر قواعد بيانات المتجهات.",
    demoTitle: "محاكي المنتج التفاعلي",
    demoSub: "اختبر علامات تبويب المحاكي لمعاينة تقييمات الأعراض، وتقارير المختبر، والدردشة الطبية.",
    trustTitle: "الأمان والامتثال ذو الدرجة السريرية",
    biomarkerTitle: "فهرس المؤشرات الحيوية التفاعلي",
    biomarkerSub: "المعايير المرجعية لمؤشرات الصحة المخططة مباشرة داخل لوحة تحكم المريض."
  }
};

export default function LandingPage() {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
  const [locale, setLocale] = useState('en');
  const t = TRANSLATIONS[locale] || TRANSLATIONS.en;
  
  // Theme state
  const [theme, setTheme] = useState(() => localStorage.getItem('theme') || 'light');
  
  // Live simulated biosensors in Hero Section
  const [bpm, setBpm] = useState(72);
  const [spo2, setSpo2] = useState(98);
  const [hrv, setHrv] = useState(54);

  // Stepper timeline state
  const [stepperActiveStep, setStepperActiveStep] = useState(0);

  // Biomarkers directory state
  const [biomarkerCategory, setBiomarkerCategory] = useState('cardio');

  // Mobile menu open
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    // Initial theme set
    if (theme === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }, [theme]);

  // Simulate updating biosensors parameters
  useEffect(() => {
    const interval = setInterval(() => {
      setBpm(prev => {
        const delta = Math.random() > 0.5 ? 1 : -1;
        const next = prev + delta;
        return next >= 68 && next <= 78 ? next : 72;
      });
      setSpo2(prev => {
        const delta = Math.random() > 0.85 ? (Math.random() > 0.5 ? 1 : -1) : 0;
        const next = prev + delta;
        return next >= 97 && next <= 100 ? next : 98;
      });
      setHrv(prev => {
        const delta = Math.round((Math.random() - 0.5) * 4);
        const next = prev + delta;
        return next >= 45 && next <= 65 ? next : 54;
      });
    }, 3000);
    return () => clearInterval(interval);
  }, []);

  const toggleTheme = () => {
    const nextTheme = theme === 'light' ? 'dark' : 'light';
    setTheme(nextTheme);
    localStorage.setItem('theme', nextTheme);
  };

  return (
    <div className="min-h-screen bg-background text-foreground transition-colors duration-300 overflow-x-hidden selection:bg-teal-500 selection:text-white font-sans antialiased">
      
      {/* 1. Header Navigation Bar (Glassmorphic) */}
      <header className="h-16 border-b border-border bg-background/80 text-foreground backdrop-blur-md px-6 flex items-center justify-between sticky top-0 z-50 transition-all">
        <div className="flex items-center gap-2.5">
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 72 72" fill="none" className="w-8 h-8 shrink-0">
            <path fill="#0d9488" fillRule="evenodd" d="M24,16 H48 A8,8 0 0 1 56,24 V48 A8,8 0 0 1 48,56 H24 A8,8 0 0 1 16,48 V24 A8,8 0 0 1 24,16 Z M32,26 H40 V32 H46 V40 H40 V46 H32 V40 H26 V32 H32 Z" />
          </svg>
          <span className="font-black text-base tracking-tight text-foreground uppercase">MedAssist AI</span>
        </div>

        {/* Desktop Nav Links */}
        <nav className="hidden md:flex items-center gap-6 text-xs font-bold text-muted-foreground">
          <a href="#features" className="hover:text-foreground transition-colors">{t.navFeatures}</a>
          <a href="#how" className="hover:text-foreground transition-colors">{t.navHow}</a>
          <a href="#demo" className="hover:text-foreground transition-colors">{t.navDemo}</a>
          <a href="#biomarkers" className="hover:text-foreground transition-colors">{t.navBiomarkers}</a>
          <a href="#testimonials" className="hover:text-foreground transition-colors">{t.navReviews}</a>
          <a href="#faq" className="hover:text-foreground transition-colors">{t.navFAQ}</a>
        </nav>

        <div className="flex items-center gap-3">
          {/* Dark Mode Toggle */}
          <button 
            onClick={toggleTheme} 
            className="p-2 text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-white rounded-lg hover:bg-muted transition-colors cursor-pointer"
            aria-label="Toggle Theme"
          >
            {theme === 'light' ? <Moon className="w-4 h-4" /> : <Sun className="w-4 h-4 text-amber-400" />}
          </button>
          
          {isAuthenticated ? (
            <Link to={ROUTES.DASHBOARD}>
              <Button size="sm" className="font-bold text-xs bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors">Dashboard</Button>
            </Link>
          ) : (
            <>
              <Link to={ROUTES.LOGIN} className="hidden sm:inline-block">
                <Button variant="ghost" size="sm" className="font-bold text-xs text-muted-foreground hover:bg-muted/50 rounded">Login</Button>
              </Link>
              <Link to={ROUTES.REGISTER}>
                <Button size="sm" className="font-bold text-xs bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors">Get Started</Button>
              </Link>
            </>
          )}

          {/* Mobile Menu trigger */}
          <button 
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            className="p-2 md:hidden text-muted-foreground hover:text-foreground rounded-lg hover:bg-muted transition-colors"
          >
            {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
          </button>
        </div>
      </header>

      {/* Mobile Drawer */}
      <AnimatePresence>
        {mobileMenuOpen && (
          <motion.div 
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            className="md:hidden border-b border-border bg-card/95 backdrop-blur px-6 py-4 flex flex-col gap-4 text-sm font-bold text-muted-foreground z-40 relative"
          >
            <a href="#features" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navFeatures}</a>
            <a href="#how" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navHow}</a>
            <a href="#demo" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navDemo}</a>
            <a href="#biomarkers" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navBiomarkers}</a>
            <a href="#testimonials" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navReviews}</a>
            <a href="#faq" onClick={() => setMobileMenuOpen(false)} className="hover:text-foreground py-1.5 transition-colors">{t.navFAQ}</a>
            <hr className="border-border/60" />
            <div className="flex gap-4">
              {isAuthenticated ? (
                <Link to={ROUTES.DASHBOARD} onClick={() => setMobileMenuOpen(false)} className="flex-1">
                  <Button className="w-full font-bold text-xs bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors">Dashboard</Button>
                </Link>
              ) : (
                <>
                  <Link to={ROUTES.LOGIN} onClick={() => setMobileMenuOpen(false)} className="flex-1">
                    <Button variant="outline" className="w-full font-bold text-xs rounded border-border">Login</Button>
                  </Link>
                  <Link to={ROUTES.REGISTER} onClick={() => setMobileMenuOpen(false)} className="flex-1">
                    <Button className="w-full font-bold text-xs bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors">Register</Button>
                  </Link>
                </>
              )}
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* 2. Section 1: Hero (Above the Fold) */}
      <section className="relative min-h-[calc(100vh-4rem)] py-16 px-6 flex items-center bg-[radial-gradient(ellipse_80%_80%_at_50%_-20%,rgba(13,148,136,0.15),rgba(255,255,255,0))] dark:bg-[radial-gradient(ellipse_80%_80%_at_50%_-20%,rgba(13,148,136,0.22),rgba(0,0,0,0))]">
        
        {/* Background grids decoration */}
        <div className="absolute inset-0 opacity-[0.03] dark:opacity-[0.05] bg-[linear-gradient(to_right,#808080_1px,transparent_1px),linear-gradient(to_bottom,#808080_1px,transparent_1px)] bg-[size:32px_32px] pointer-events-none" />
        
        <div className="max-w-4xl mx-auto w-full flex flex-col items-center text-center gap-10 relative z-10">
          
          {/* Centered Heading, CTA and stats */}
          <motion.div 
            initial={{ opacity: 0, y: 30 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.6 }}
            className="space-y-6 flex flex-col items-center text-center max-w-3xl"
          >
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[10px] font-bold bg-teal-50 dark:bg-teal-950/30 text-teal-700 dark:text-teal-400 border border-teal-200/50 dark:border-teal-900/30 w-fit select-none shadow-sm mx-auto">
              <Sparkle className="w-3.5 h-3.5 animate-spin text-teal-600 dark:text-teal-400" />
              {t.heroBadge}
            </span>
            <h1 className="text-4xl md:text-5xl lg:text-6xl font-black text-foreground tracking-tight leading-[1.08] select-none text-center">
              {t.heroTitle.split('&').map((text, idx) => (
                <span key={idx}>
                  {idx > 0 && <span className="bg-gradient-to-r from-teal-500 to-indigo-500 bg-clip-text text-transparent"> & </span>}
                  {text}
                </span>
              ))}
            </h1>
            <p className="text-xs sm:text-sm text-muted-foreground leading-relaxed max-w-2xl font-semibold text-center mx-auto">
              {t.heroDesc}
            </p>

            <div className="flex flex-col sm:flex-row gap-3 pt-2 justify-center w-full">
              <Link to={isAuthenticated ? ROUTES.DASHBOARD : ROUTES.REGISTER}>
                <Button className="w-full sm:w-auto h-11 px-6 bg-teal-600 hover:bg-teal-700 text-white font-bold rounded shadow-md shadow-teal-500/20 hover:scale-[1.01] transition-all">
                  {isAuthenticated ? "Go to Dashboard" : t.ctaGetStarted} <ChevronRight className="w-4 h-4 ml-1" />
                </Button>
              </Link>
              <a href="#demo">
                <Button variant="outline" className="w-full sm:w-auto h-11 px-6 border-border font-bold rounded hover:bg-muted transition-colors">
                  {t.ctaSeeDemo}
                </Button>
              </a>
            </div>

            {/* Staggered Floating Stats Card Pills */}
            <motion.div 
              initial="hidden"
              animate="show"
              variants={{
                hidden: { opacity: 0 },
                show: {
                  opacity: 1,
                  transition: { staggerChildren: 0.12 }
                }
              }}
              className="flex flex-wrap gap-3 pt-6 justify-center"
            >
              <StatPill icon={ShieldCheck} label="Clinical RAG Validation" value="Grounded" />
              <StatPill icon={Lock} label="HIPAA Guard Standard" value="Encrypted" />
              <StatPill icon={Clock} label="EasyOCR Compilation" value="Instant" />
            </motion.div>
          </motion.div>

          {/* Premium Interactive SVG Heartbeat & AI Sparkles (Centered) */}
          <motion.div 
            initial={{ opacity: 0, scale: 0.95 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={{ duration: 0.8, delay: 0.2 }}
            className="flex justify-center items-center relative w-full"
          >
            <motion.div
              animate={{ y: [-6, 0, -6] }}
              transition={{ duration: 4, repeat: Infinity, ease: "easeInOut" }}
              className="w-full max-w-[420px] bg-card text-card-foreground border border-border p-6 rounded-2xl shadow-xl relative overflow-hidden backdrop-blur-sm"
            >
              <div className="absolute top-0 left-0 right-0 h-1.5 bg-gradient-to-r from-teal-500 to-indigo-500" />
              
              {/* ECG Pulse Grid Canvas */}
              <div className="relative mb-5 bg-slate-950/5 dark:bg-slate-950/30 p-2 rounded-xl border border-border/40">
                <svg viewBox="0 0 320 180" className="w-full h-auto text-teal-600/10 dark:text-teal-400/10 select-none">
                  <defs>
                    <pattern id="gridPattern" width="20" height="20" patternUnits="userSpaceOnUse">
                      <path d="M 20 0 L 0 0 0 20" fill="none" stroke="currentColor" strokeWidth="0.5" />
                    </pattern>
                  </defs>
                  <rect width="100%" height="100%" fill="url(#gridPattern)" />
                  
                  {/* Glowing background path */}
                  <path
                    d="M 10 90 L 80 90 L 95 60 L 110 130 L 125 30 L 140 120 L 155 90 L 310 90"
                    fill="none"
                    stroke="#14b8a6"
                    strokeWidth="2.5"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    opacity="0.2"
                  />
                  {/* Animated path */}
                  <motion.path
                    d="M 10 90 L 80 90 L 95 60 L 110 130 L 125 30 L 140 120 L 155 90 L 310 90"
                    fill="none"
                    stroke="url(#pulseGradient)"
                    strokeWidth="3.5"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    initial={{ pathLength: 0 }}
                    animate={{ pathLength: 1 }}
                    transition={{ duration: 2.5, repeat: Infinity, ease: "linear" }}
                  />
                  
                  <linearGradient id="pulseGradient" x1="0%" y1="0%" x2="100%" y2="0%">
                    <stop offset="0%" stopColor="#0d9488" stopOpacity="0.8" />
                    <stop offset="50%" stopColor="#14b8a6" stopOpacity="1" />
                    <stop offset="100%" stopColor="#6366f1" stopOpacity="0.8" />
                  </linearGradient>
                </svg>
                <div className="absolute top-4 left-4 flex items-center gap-1.5">
                  <Activity className="w-4 h-4 text-teal-500 animate-pulse" />
                  <span className="text-[10px] font-black uppercase tracking-widest text-slate-500 dark:text-slate-400">ECG Biosensor</span>
                </div>
                <div className="absolute bottom-4 right-4 flex items-center gap-1">
                  <span className="h-1.5 w-1.5 rounded-full bg-emerald-500 animate-ping" />
                  <span className="text-[8px] font-bold text-emerald-500 uppercase tracking-widest">Active</span>
                </div>
              </div>

              {/* Dynamic Simulated Sensor Outputs */}
              <div className="grid grid-cols-3 gap-3">
                <div className="bg-muted/40 p-3 rounded-2xl border border-border/40 text-center">
                  <span className="text-[9px] font-bold text-muted-foreground uppercase tracking-wider block">Heart Rate</span>
                  <span className="text-lg font-black text-foreground tabular-nums flex items-baseline justify-center gap-0.5 mt-0.5">
                    {bpm} <span className="text-[10px] font-bold text-slate-400">BPM</span>
                  </span>
                </div>
                <div className="bg-muted/40 p-3 rounded-2xl border border-border/40 text-center">
                  <span className="text-[9px] font-bold text-muted-foreground uppercase tracking-wider block">SpO2 Level</span>
                  <span className="text-lg font-black text-foreground tabular-nums flex items-baseline justify-center gap-0.5 mt-0.5">
                    {spo2} <span className="text-[10px] font-bold text-slate-400">%</span>
                  </span>
                </div>
                <div className="bg-muted/40 p-3 rounded-2xl border border-border/40 text-center">
                  <span className="text-[9px] font-bold text-muted-foreground uppercase tracking-wider block">HRV Score</span>
                  <span className="text-lg font-black text-foreground tabular-nums flex items-baseline justify-center gap-0.5 mt-0.5">
                    {hrv} <span className="text-[10px] font-bold text-slate-400">ms</span>
                  </span>
                </div>
              </div>

              {/* Floating mini status badge */}
              <div className="mt-4 pt-3 border-t border-border/40 flex items-center justify-between text-[10px] text-muted-foreground font-semibold">
                <span className="flex items-center gap-1 text-slate-400">
                  <ShieldCheck className="w-3.5 h-3.5 text-teal-600" /> Database AES-256 Enabled
                </span>
                <span className="text-[9px] bg-indigo-50 dark:bg-indigo-950/35 text-indigo-600 dark:text-indigo-400 px-2 py-0.5 rounded-md font-mono border border-indigo-150/20">
                  SSL Secure
                </span>
              </div>
            </motion.div>

            {/* Glowing lights background decoration */}
            <div className="absolute -top-10 -right-10 w-28 h-28 bg-teal-500/10 rounded-full blur-[40px] pointer-events-none" />
            <div className="absolute -bottom-10 -left-10 w-28 h-28 bg-indigo-500/10 rounded-full blur-[40px] pointer-events-none" />
          </motion.div>
        </div>
      </section>

      {/* 3. Section 2: Trust & Security Logos Bar */}
      <section className="bg-muted/30 border-y border-border py-6 px-6 overflow-hidden select-none">
        <div className="max-w-6xl mx-auto flex flex-col lg:flex-row items-center justify-between gap-6">
          <span className="text-[10px] font-black text-slate-400 dark:text-slate-500 uppercase tracking-widest shrink-0 flex items-center gap-1.5">
            <Shield className="w-4 h-4 text-teal-600" /> Clinical Security Integrations
          </span>
          
          {/* Marquee list */}
          <div className="w-full overflow-hidden relative">
            <div className="flex justify-around gap-8 min-w-max lg:min-w-fit animate-marquee lg:animate-none">
              <TrustStat icon={ShieldCheck} text="HIPAA Security Standards Compliant" />
              <TrustStat icon={Key} text="256-Bit Data Encryption" />
              <TrustStat icon={Globe} text="7 Global Translation Locales" />
              <TrustStat icon={Activity} text="99.9% Cloud Uptime Guarantee" />
              <TrustStat icon={Star} text="Aesthetic Clinical Interface" />
            </div>
          </div>
        </div>
      </section>

      {/* 4. Section 3: Feature Deep-Dive Matrix */}
      <section id="features" className="py-24 px-6 max-w-6xl mx-auto space-y-16">
        <div className="text-center max-w-xl mx-auto space-y-3">
          <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Platform Matrix</span>
          <h2 className="text-3xl md:text-4xl font-black text-foreground tracking-tight">{t.featureTitle}</h2>
          <p className="text-xs text-muted-foreground leading-relaxed font-semibold">
            {t.featureSub}
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-8">
          <FeatureCard
            icon={Stethoscope}
            title="Clinical Symptom Scan"
            desc="Transcribe health complaints in plain language to generate differentials, classifying severity ranges."
            gradient="from-blue-500/10 to-indigo-500/10 border-blue-500/20"
            bullets={[
              "Natural Language Symptom Checks",
              "Urgency Assessment Matrix",
              "ICD-10 Pathology Match Mapping"
            ]}
          />
          <FeatureCard
            icon={FileText}
            title="Lab PDF Parser (OCR)"
            desc="Extract and structure panel biomarkers, scanning out-of-bounds metrics against parameters."
            gradient="from-teal-500/10 to-emerald-500/10 border-teal-500/20"
            bullets={[
              "Layout-Aware OCR Digitization",
              "Normal/High/Critical Range Flags",
              "Structural Extraction Logs"
            ]}
          />
          <FeatureCard
            icon={MessageSquare}
            title="Grounded Guideline Chat"
            gradient="from-violet-500/10 to-purple-500/10 border-violet-500/20"
            desc="Coordinate details with clinical models grounded securely in Vector DB references."
            bullets={[
              "Retrieval-Augmented Medical RAG",
              "Real-time Stream Response (SSE)",
              "Verified Source Guidelines Citations"
            ]}
          />
        </div>
      </section>

      {/* 5. Section 4: Operational Timeline Stepper */}
      <section id="how" className="py-24 bg-muted/20 border-y border-border px-6">
        <div className="max-w-6xl mx-auto space-y-16">
          <div className="text-center max-w-xl mx-auto space-y-3">
            <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Operations Router</span>
            <h2 className="text-3xl md:text-4xl font-black text-foreground tracking-tight">{t.howTitle}</h2>
            <p className="text-xs text-muted-foreground leading-relaxed font-semibold">
              {t.howSub}
            </p>
          </div>

          {/* Stepper Grid Container */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            
            {/* Left Column: Interactive Steps List */}
            <div className="lg:col-span-6 space-y-4">
              <TimelineStep 
                num="1" 
                title="Symptom & Document Upload" 
                desc="Patients drop PDF lab files or type active complaints. Layouts undergo optical character processing (EasyOCR)." 
                active={stepperActiveStep === 0}
                onClick={() => setStepperActiveStep(0)}
              />
              <TimelineStep 
                num="2" 
                title="Guideline Vector Embedding Matching" 
                desc="Systems query similarity matrices against localized database manuals (e.g. ADA, CDC clinical guidelines)." 
                active={stepperActiveStep === 1}
                onClick={() => setStepperActiveStep(1)}
              />
              <TimelineStep 
                num="3" 
                title="Mistral Inference & Logic Filter" 
                desc="Medical parameters parse through LLM reasoning clusters restricted to grounded context vector scopes." 
                active={stepperActiveStep === 2}
                onClick={() => setStepperActiveStep(2)}
              />
              <TimelineStep 
                num="4" 
                title="Secure Encrypted Dashboard Output" 
                desc="Outputs record structured metrics maps and initialize secure real-time follow-up consultation chat." 
                active={stepperActiveStep === 3}
                onClick={() => setStepperActiveStep(3)}
              />
            </div>

            {/* Right Column: Visual Technical Mockup Display */}
            <div className="lg:col-span-6 flex justify-center items-center">
              <div className="w-full max-w-[420px] bg-card border border-border p-6 rounded-2xl shadow-lg relative min-h-[300px] flex flex-col justify-between overflow-hidden">
                <div className="absolute top-0 left-0 right-0 h-1 bg-teal-500" />
                
                <AnimatePresence mode="wait">
                  {stepperActiveStep === 0 && (
                    <motion.div 
                      key="step0"
                      initial={{ opacity: 0, scale: 0.97 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.97 }}
                      transition={{ duration: 0.2 }}
                      className="space-y-4 flex-1 flex flex-col justify-between"
                    >
                      <div>
                        <div className="flex justify-between items-center border-b border-border/40 pb-2 mb-2">
                          <span className="text-[9px] font-black uppercase text-slate-400 flex items-center gap-1"><Cpu className="w-3.5 h-3.5 text-teal-600" /> Intake OCR Digitizer</span>
                          <span className="text-[9px] bg-amber-500/10 text-amber-500 px-1.5 py-0.5 rounded font-mono font-bold animate-pulse border border-amber-500/10">Extracting...</span>
                        </div>
                        <p className="text-xs font-bold text-foreground">Complete Metabolic Panel Document:</p>
                        <div className="bg-slate-950/5 dark:bg-slate-950/25 p-3 rounded-lg border border-border/40 font-mono text-[9px] text-muted-foreground leading-normal mt-2">
                          <span className="text-teal-600 dark:text-teal-400 font-bold">[BoundingBox Match]</span> Glucose: 118 mg/dL (High)<br />
                          <span className="text-teal-600 dark:text-teal-400 font-bold">[BoundingBox Match]</span> Serum Creatinine: 1.45 mg/dL (Critical)<br />
                          <span className="text-slate-400 font-bold">[BoundingBox Match]</span> Hemoglobin: 14.6 g/dL (Normal)
                        </div>
                      </div>
                      <div className="flex gap-2 justify-center items-center text-[10px] text-slate-400">
                        <FileSpreadsheet className="w-4.5 h-4.5 text-teal-600 animate-bounce" />
                        <span>OCR layout coordinates extracted. Mapping vectors...</span>
                      </div>
                    </motion.div>
                  )}

                  {stepperActiveStep === 1 && (
                    <motion.div 
                      key="step1"
                      initial={{ opacity: 0, scale: 0.97 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.97 }}
                      transition={{ duration: 0.2 }}
                      className="space-y-4 flex-1 flex flex-col justify-between"
                    >
                      <div>
                        <div className="flex justify-between items-center border-b border-border/40 pb-2 mb-2">
                          <span className="text-[9px] font-black uppercase text-slate-400 flex items-center gap-1"><Database className="w-3.5 h-3.5 text-teal-600" /> Vector Similarity Matrix</span>
                          <span className="text-[9px] bg-emerald-500/10 text-emerald-500 px-1.5 py-0.5 rounded font-mono font-bold border border-emerald-500/10">Ingested</span>
                        </div>
                        <p className="text-xs font-bold text-foreground">Cosine Matches (threshold 0.82):</p>
                        <div className="space-y-2 mt-2">
                          <div className="flex justify-between text-[10px] font-bold border-b border-border/20 py-1">
                            <span className="truncate max-w-[220px]">ADA_Diabetes_Care_2026.pdf</span>
                            <span className="text-teal-600 dark:text-teal-400 font-mono">0.945 Similarity</span>
                          </div>
                          <div className="flex justify-between text-[10px] font-bold border-b border-border/20 py-1">
                            <span className="truncate max-w-[220px]">NKF_Kidney_Dysfunction_Reference.pdf</span>
                            <span className="text-teal-600 dark:text-teal-400 font-mono">0.892 Similarity</span>
                          </div>
                          <div className="flex justify-between text-[10px] font-bold border-b border-border/20 py-1">
                            <span className="truncate max-w-[220px]">Merck_Clinical_Practice_Manual.pdf</span>
                            <span className="text-teal-600 dark:text-teal-400 font-mono">0.841 Similarity</span>
                          </div>
                        </div>
                      </div>
                      <p className="text-[9px] text-slate-400 text-center">Grounding contexts passed as system query prompt variables.</p>
                    </motion.div>
                  )}

                  {stepperActiveStep === 2 && (
                    <motion.div 
                      key="step2"
                      initial={{ opacity: 0, scale: 0.97 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.97 }}
                      transition={{ duration: 0.2 }}
                      className="space-y-4 flex-1 flex flex-col justify-between"
                    >
                      <div>
                        <div className="flex justify-between items-center border-b border-border/40 pb-2 mb-2">
                          <span className="text-[9px] font-black uppercase text-slate-400 flex items-center gap-1"><Cpu className="w-3.5 h-3.5 text-indigo-500" /> Reasoning Log</span>
                          <span className="text-[9px] bg-indigo-500/10 text-indigo-500 px-1.5 py-0.5 rounded font-mono font-bold border border-indigo-500/10">Inference</span>
                        </div>
                        <div className="bg-slate-950/5 dark:bg-slate-950/25 p-3 rounded-lg border border-border/40 font-mono text-[9px] text-muted-foreground leading-relaxed">
                          <span className="text-indigo-500 font-bold">&gt; System:</span> Filter prompt restricted to vectors context.<br />
                          <span className="text-indigo-500 font-bold">&gt; Run LLM:</span> Analyzing glucose (118) + creatinine (1.45)...<br />
                          <span className="text-emerald-500 font-bold">&gt; Suggestion:</span> Flagging moderate hyperglycemia and glomerular filtration decrease. Advise hydration, check eGFR metrics.
                        </div>
                      </div>
                      <div className="flex items-center gap-2 text-[10px] text-slate-400">
                        <RefreshCw className="w-4 h-4 text-indigo-500 animate-spin" />
                        <span>Applying clinical safety guard filters...</span>
                      </div>
                    </motion.div>
                  )}

                  {stepperActiveStep === 3 && (
                    <motion.div 
                      key="step3"
                      initial={{ opacity: 0, scale: 0.97 }}
                      animate={{ opacity: 1, scale: 1 }}
                      exit={{ opacity: 0, scale: 0.97 }}
                      transition={{ duration: 0.2 }}
                      className="space-y-4 flex-1 flex flex-col justify-between"
                    >
                      <div className="space-y-2">
                        <div className="flex justify-between items-center border-b border-border/40 pb-2 mb-2">
                          <span className="text-[9px] font-black uppercase text-slate-400 flex items-center gap-1"><ShieldCheck className="w-3.5 h-3.5 text-emerald-500" /> Report Finalized</span>
                          <span className="text-[9px] bg-emerald-500/10 text-emerald-500 px-1.5 py-0.5 rounded font-mono font-bold border border-emerald-500/10">Success</span>
                        </div>
                        <div className="border border-border/60 p-3 rounded-xl bg-muted/20 space-y-1">
                          <div className="flex justify-between text-xs font-bold">
                            <span>Diagnostic Urgency</span>
                            <span className="text-orange-500">Medium Severity</span>
                          </div>
                          <p className="text-[10px] text-slate-400 leading-normal">
                            Reports successfully logged in portal. Follow-up consultation active in grounded RAG chat.
                          </p>
                        </div>
                      </div>
                      <div className="flex gap-2 pt-2">
                        <Button size="sm" className="flex-1 text-[10px] font-bold h-8 bg-slate-900 text-white dark:bg-slate-800 rounded"><Download className="w-3.5 h-3.5 mr-1" /> PDF Export</Button>
                        <Button size="sm" variant="outline" className="flex-1 text-[10px] font-bold h-8 border-border rounded"><Key className="w-3.5 h-3.5 mr-1" /> SHA256 Verification</Button>
                      </div>
                    </motion.div>
                  )}
                </AnimatePresence>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 6. Section 5: The Interactive Product Simulator Widget */}
      <section id="demo" className="py-24 px-6 max-w-5xl mx-auto">
        <div className="text-center max-w-xl mx-auto space-y-3 mb-12">
          <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Clinical Tryout</span>
          <h2 className="text-3xl md:text-4xl font-black text-foreground tracking-tight">{t.demoTitle}</h2>
          <p className="text-xs text-muted-foreground leading-relaxed font-semibold">
            {t.demoSub}
          </p>
        </div>
        
        <ProductSimulator />
      </section>

      {/* 7. Section 6: Language Support & Rotator Globe */}
      <section className="py-24 bg-muted/20 border-y border-border px-6">
        <div className="max-w-6xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
          <div className="lg:col-span-7 space-y-6 text-left">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[10px] font-bold bg-teal-50 dark:bg-teal-950/30 text-teal-700 dark:text-teal-400 border border-teal-200/50 dark:border-teal-900/30 w-fit select-none">
              <Globe className="w-3.5 h-3.5 text-teal-600 animate-pulse" />
              Multilingual Locale Router
            </span>
            <h2 className="text-3xl lg:text-4xl font-black tracking-tight text-foreground leading-tight">
              Clinically Grounded in 7 Global Languages
            </h2>
            <p className="text-xs text-muted-foreground leading-relaxed max-w-md font-semibold">
              MedAssist AI processes local symptom descriptions and references international diagnostic guides. Toggle any language below to preview how it adapts the hero section!
            </p>
            
            {/* Click to change page locale */}
            <div className="flex flex-wrap gap-2.5">
              <LanguageBadge flag="🇺🇸" code="en" name="English" active={locale === 'en'} onClick={setLocale} />
              <LanguageBadge flag="🇮🇳" code="hi" name="हिन्दी" active={locale === 'hi'} onClick={setLocale} />
              <LanguageBadge flag="🇮🇳" code="te" name="తెలుగు" active={locale === 'te'} onClick={setLocale} />
              <LanguageBadge flag="🇪🇸" code="es" name="Español" active={locale === 'es'} onClick={setLocale} />
              <LanguageBadge flag="🇫🇷" code="fr" name="Français" active={locale === 'fr'} onClick={setLocale} />
              <LanguageBadge flag="🇩🇪" code="de" name="Deutsch" active={locale === 'de'} onClick={setLocale} />
              <LanguageBadge flag="🇪🇬" code="ar" name="العربية" active={locale === 'ar'} onClick={setLocale} />
            </div>
          </div>

          {/* Rotating Wireframe SVG Sphere Globe */}
          <div className="lg:col-span-5 flex justify-center items-center relative select-none">
            <motion.div
              animate={{ rotate: 360 }}
              transition={{ repeat: Infinity, duration: 45, ease: "linear" }}
              className="w-64 h-64 border border-dashed border-border rounded-full flex items-center justify-center relative bg-card/10 shadow-inner"
            >
              <svg viewBox="0 0 200 200" className="w-48 h-48 text-teal-600/30 dark:text-teal-400/20">
                <circle cx="100" cy="100" r="80" stroke="currentColor" strokeWidth="1" strokeDasharray="3 3" fill="none" />
                <ellipse cx="100" cy="100" rx="80" ry="25" stroke="currentColor" strokeWidth="1" strokeDasharray="3 3" fill="none" />
                <ellipse cx="100" cy="100" rx="25" ry="80" stroke="currentColor" strokeWidth="1" strokeDasharray="3 3" fill="none" />
                <path d="M100 20 V180 M20 100 H180" stroke="currentColor" strokeWidth="1" strokeDasharray="3 3" />
              </svg>
              <div className="absolute top-1/4 left-1/4 h-3.5 w-3.5 rounded-full bg-teal-500/20 animate-ping" />
              <div className="absolute bottom-1/4 right-1/4 h-3.5 w-3.5 rounded-full bg-indigo-500/20 animate-ping" />
            </motion.div>
          </div>
        </div>
      </section>

      {/* 8. Section 7: Auto-Advancing Testimonials */}
      <section id="testimonials" className="py-24 px-6 max-w-4xl mx-auto space-y-12 text-center">
        <div className="space-y-3">
          <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Patient Verification</span>
          <h2 className="text-3xl font-black text-foreground">Verified Testimonials</h2>
          <p className="text-xs text-muted-foreground font-semibold">Hear how patients and healthcare coordinators use MedAssist AI to manage diagnostic trends.</p>
        </div>
        <TestimonialsCarousel />
      </section>

      {/* 9. Section 8: Interactive Biomarker Index */}
      <section id="biomarkers" className="py-24 bg-muted/20 border-y border-border px-6">
        <div className="max-w-4xl mx-auto space-y-12">
          <div className="text-center max-w-xl mx-auto space-y-3">
            <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Portal Metrics Index</span>
            <h2 className="text-3xl font-black text-foreground">{t.biomarkerTitle}</h2>
            <p className="text-xs text-muted-foreground leading-relaxed font-semibold">
              {t.biomarkerSub}
            </p>
          </div>

          <div className="flex justify-center gap-2.5 mb-6">
            <button 
              onClick={() => setBiomarkerCategory('cardio')}
              className={`px-3 py-1.5 rounded-xl border text-[11px] font-black cursor-pointer shadow-sm transition-all ${
                biomarkerCategory === 'cardio' ? 'bg-teal-500 text-white border-teal-500' : 'bg-card text-foreground border-border hover:bg-muted'
              }`}
            >
              Cardiovascular
            </button>
            <button 
              onClick={() => setBiomarkerCategory('metabolic')}
              className={`px-3 py-1.5 rounded-xl border text-[11px] font-black cursor-pointer shadow-sm transition-all ${
                biomarkerCategory === 'metabolic' ? 'bg-teal-500 text-white border-teal-500' : 'bg-card text-foreground border-border hover:bg-muted'
              }`}
            >
              Metabolic
            </button>
            <button 
              onClick={() => setBiomarkerCategory('renal')}
              className={`px-3 py-1.5 rounded-xl border text-[11px] font-black cursor-pointer shadow-sm transition-all ${
                biomarkerCategory === 'renal' ? 'bg-teal-500 text-white border-teal-500' : 'bg-card text-foreground border-border hover:bg-muted'
              }`}
            >
              Renal & Liver
            </button>
            <button 
              onClick={() => setBiomarkerCategory('hematology')}
              className={`px-3 py-1.5 rounded-xl border text-[11px] font-black cursor-pointer shadow-sm transition-all ${
                biomarkerCategory === 'hematology' ? 'bg-teal-500 text-white border-teal-500' : 'bg-card text-foreground border-border hover:bg-muted'
              }`}
            >
              Hematology
            </button>
          </div>

          <Card className="border-border bg-card text-card-foreground shadow-lg p-6 space-y-4">
            <AnimatePresence mode="wait">
              {biomarkerCategory === 'cardio' && (
                <motion.div 
                  key="cardio"
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="space-y-4"
                >
                  <MockBiomarkerRow name="Total Cholesterol" value={188.0} unit="mg/dL" percentage={45} status="Normal" color="bg-emerald-500" desc="Lipid component showing aggregate fats index." />
                  <MockBiomarkerRow name="LDL Cholesterol" value={168.0} unit="mg/dL" percentage={85} status="Critical" color="bg-red-500" desc="Low-Density Lipoprotein. Elevated values lead to artery plaque build-up." />
                  <MockBiomarkerRow name="Triglycerides" value={142.0} unit="mg/dL" percentage={60} status="Normal" color="bg-emerald-500" desc="Blood fats storing unused calories from metabolic processing." />
                </motion.div>
              )}

              {biomarkerCategory === 'metabolic' && (
                <motion.div 
                  key="metabolic"
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="space-y-4"
                >
                  <MockBiomarkerRow name="Fasting Blood Glucose" value={118.0} unit="mg/dL" percentage={78} status="High" color="bg-amber-500" desc="Fasting carbohydrate sugar indicator. Values over 100 suggest pre-diabetic risk." />
                  <MockBiomarkerRow name="HbA1c" value={5.4} unit="%" percentage={35} status="Normal" color="bg-emerald-500" desc="3-month average glucose retention score. Reference bounds: < 5.7% Normal." />
                </motion.div>
              )}

              {biomarkerCategory === 'renal' && (
                <motion.div 
                  key="renal"
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="space-y-4"
                >
                  <MockBiomarkerRow name="Serum Creatinine" value={1.45} unit="mg/dL" percentage={88} status="Critical" color="bg-red-500" desc="Waste product of muscle breakdown. Elevated values signal reduced renal filtration." />
                  <MockBiomarkerRow name="Albumin" value={4.2} unit="g/dL" percentage={50} status="Normal" color="bg-emerald-500" desc="Liver-generated protein. Imbalances point to liver synthesis deficiencies." />
                </motion.div>
              )}

              {biomarkerCategory === 'hematology' && (
                <motion.div 
                  key="hematology"
                  initial={{ opacity: 0, y: 10 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -10 }}
                  className="space-y-4"
                >
                  <MockBiomarkerRow name="Hemoglobin (Hb)" value={14.6} unit="g/dL" percentage={72} status="Normal" color="bg-emerald-500" desc="Iron-rich protein in red blood cells that transports vital oxygen." />
                  <MockBiomarkerRow name="White Blood Cells (WBC)" value={6.8} unit="x10^3/uL" percentage={48} status="Normal" color="bg-emerald-500" desc="Immune system cells. High values indicate infectious or active inflammatory response." />
                </motion.div>
              )}
            </AnimatePresence>
          </Card>
        </div>
      </section>

      {/* 10. Section 9: FAQ Accordion */}
      <section id="faq" className="py-24 px-6 max-w-3xl mx-auto space-y-12">
        <div className="text-center max-w-xl mx-auto space-y-3">
          <span className="text-[10px] font-bold text-teal-600 dark:text-teal-400 uppercase tracking-widest block font-black">Information Panel</span>
          <h2 className="text-3xl font-black text-foreground">Frequently Asked Questions</h2>
          <p className="text-xs text-muted-foreground font-semibold">General medical safety rules, vector grounding specifications, and system operations.</p>
        </div>
        
        <FaqAccordion />
      </section>

      {/* 11. Section 10: Clinical Security Trust Center Detail Card */}
      <section className="py-16 px-6 max-w-4xl mx-auto">
        <div className="border border-border/80 rounded-3xl bg-card text-card-foreground p-8 shadow-md relative overflow-hidden">
          <div className="absolute top-0 right-0 w-24 h-24 bg-teal-500/5 rounded-full blur-2xl pointer-events-none" />
          <div className="flex flex-col md:flex-row gap-6 items-start md:items-center justify-between">
            <div className="space-y-2 max-w-md">
              <span className="text-[9px] font-black text-teal-600 dark:text-teal-400 uppercase tracking-widest flex items-center gap-1.5"><ShieldCheck className="w-4 h-4" /> HIPAA Compliance Guard Standard</span>
              <h3 className="text-xl font-black text-foreground">{t.trustTitle}</h3>
              <p className="text-xs text-muted-foreground leading-relaxed font-semibold">
                MedAssist AI implements isolated tenant database partitions, request tunnel verification key logging, and instantaneous record deletion commands. Your parameters are strictly your own.
              </p>
            </div>
            <div className="grid grid-cols-2 gap-3 w-full md:w-auto">
              <div className="bg-muted p-3.5 rounded-2xl text-center border border-border/40">
                <span className="block text-xs font-black text-foreground">AES-256</span>
                <span className="text-[8px] font-bold text-slate-400 uppercase mt-0.5 block">File Encryption</span>
              </div>
              <div className="bg-muted p-3.5 rounded-2xl text-center border border-border/40">
                <span className="block text-xs font-black text-foreground">TLS 1.3</span>
                <span className="text-[8px] font-bold text-slate-400 uppercase mt-0.5 block">Request Tunnel</span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* 12. Section 11: High-Impact Shimmer CTA */}
      <section className="py-24 px-6 bg-gradient-to-br from-teal-950 via-slate-900 to-indigo-950 text-white text-center relative overflow-hidden border-t border-border/60">
        <div className="absolute inset-0 opacity-[0.06] bg-[linear-gradient(to_right,#808080_1px,transparent_1px),linear-gradient(to_bottom,#808080_1px,transparent_1px)] bg-[size:24px_24px] pointer-events-none" />
        <div className="absolute top-1/4 left-1/4 w-72 h-72 rounded-full bg-teal-500/10 blur-[90px] pointer-events-none" />
        <div className="absolute bottom-1/4 right-1/4 w-72 h-72 rounded-full bg-indigo-500/10 blur-[90px] pointer-events-none" />
        
        <div className="max-w-2xl mx-auto relative z-10 space-y-6">
          <h2 className="text-3xl md:text-5xl font-black tracking-tight leading-tight select-none">
            Secure Control Over Your Diagnostics Parameters
          </h2>
          <p className="text-xs text-slate-300 leading-relaxed max-w-md mx-auto font-semibold">
            Join thousands of patients who digitize medical panels and coordinate queries safely. Register your credentials today.
          </p>
          <div className="flex flex-col sm:flex-row gap-3.5 justify-center pt-2">
            <Link to={isAuthenticated ? ROUTES.DASHBOARD : ROUTES.REGISTER}>
              <Button className="w-full sm:w-auto h-11 px-6 bg-white hover:bg-slate-100 text-slate-950 font-bold border-0 rounded shadow-md">
                {isAuthenticated ? "Go to Dashboard" : "Create Free Account"}
              </Button>
            </Link>
            <a href="#demo">
              <Button variant="outline" className="w-full sm:w-auto h-11 px-6 border-white/20 text-white hover:bg-white/10 font-bold rounded">
                Try Simulator Demo
              </Button>
            </a>
          </div>
        </div>
      </section>

      {/* 13. Footer with Medical Disclaimer (Section 12) */}
      <footer className="border-t border-border bg-background pt-16 pb-8 px-6">
        <div className="max-w-6xl mx-auto space-y-10">
          <MedDisclaimer />

          <div className="grid grid-cols-2 md:grid-cols-4 gap-8 text-xs font-semibold text-muted-foreground">
            <div className="space-y-3">
              <span className="font-black text-foreground text-sm uppercase block">MedAssist AI</span>
              <p className="text-[11px] leading-relaxed font-semibold">
                An intelligence platform matching diagnostics data vectors with standard reference guidelines.
              </p>
            </div>
            <div className="space-y-3">
              <span className="font-black text-foreground text-sm uppercase block">Capabilities</span>
              <ul className="space-y-2 font-semibold">
                <li><a href="#demo" className="hover:text-foreground transition-colors">Symptom Input Checks</a></li>
                <li><a href="#demo" className="hover:text-foreground transition-colors">OCR Panel Extraction</a></li>
                <li><a href="#demo" className="hover:text-foreground transition-colors">Clinical Guidance RAG</a></li>
              </ul>
            </div>
            <div className="space-y-3">
              <span className="font-black text-foreground text-sm uppercase block">Framework</span>
              <ul className="space-y-2 font-semibold">
                <li><a href="#" className="hover:text-foreground transition-colors">Privacy Charter</a></li>
                <li><a href="#" className="hover:text-foreground transition-colors">Terms of Service</a></li>
                <li><a href="#" className="hover:text-foreground transition-colors">HIPAA Statements</a></li>
              </ul>
            </div>
            <div className="space-y-3">
              <span className="font-black text-foreground text-sm uppercase block">Channel</span>
              <ul className="space-y-2 font-semibold">
                <li><span className="block text-[11px] opacity-75">support@medassist.ai</span></li>
                <li><span className="block text-[10px] bg-emerald-500/10 text-emerald-500 border border-emerald-500/10 px-2 py-0.5 rounded w-fit uppercase font-mono">System Active</span></li>
              </ul>
            </div>
          </div>

          <div className="pt-6 border-t border-border flex flex-col sm:flex-row items-center justify-between gap-4 text-[10px] text-slate-400 dark:text-slate-500 font-bold">
            <span>&copy; {new Date().getFullYear()} MedAssist AI. Distributed under clinical security specifications.</span>
            <span>Grounding reference checks active.</span>
          </div>
        </div>
      </footer>
    </div>
  );
}

// --- Subcomponents ---

function StatPill({ icon: Icon, label, value }) {
  return (
    <span className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border border-border bg-card text-card-foreground shadow-sm select-none">
      <Icon className="w-4 h-4 text-teal-600 dark:text-teal-400" />
      <span className="text-foreground font-black text-xs">{value}</span>
      <span className="text-[9px] text-slate-400 dark:text-slate-500 font-bold tracking-wide">{label}</span>
    </span>
  );
}

function TrustStat({ icon: Icon, text }) {
  return (
    <div className="flex items-center gap-2 text-[10px] font-bold text-slate-500 dark:text-slate-400 shrink-0">
      <Icon className="w-3.5 h-3.5 text-teal-600 shrink-0" />
      <span>{text}</span>
    </div>
  );
}

function FeatureCard({ icon: Icon, title, desc, bullets, gradient }) {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
  return (
    <div className={`p-6 border rounded-2xl shadow-sm bg-card text-card-foreground hover:shadow-md transition-all duration-300 ${gradient} flex flex-col justify-between min-h-64 hover:-translate-y-1`}>
      <div>
        <div className="w-10 h-10 rounded-xl bg-muted/65 border border-border flex items-center justify-center text-teal-600 dark:text-teal-400 mb-4 shrink-0 shadow-sm">
          <Icon className="w-5 h-5" />
        </div>
        <h3 className="font-black text-foreground text-sm mb-2">{title}</h3>
        <p className="text-xs text-muted-foreground leading-relaxed mb-4 font-semibold">{desc}</p>
        <ul className="space-y-1.5 border-t border-border/40 pt-3">
          {bullets.map((b, idx) => (
            <li key={idx} className="flex items-center gap-1.5 text-xs text-muted-foreground font-semibold">
              <CheckCircle className="w-3.5 h-3.5 text-emerald-500 shrink-0" />
              <span>{b}</span>
            </li>
          ))}
        </ul>
      </div>
      <Link to={isAuthenticated ? ROUTES.DASHBOARD : ROUTES.REGISTER} className="inline-flex items-center gap-1 text-[11px] font-black text-teal-600 hover:text-teal-700 mt-6 select-none uppercase tracking-wider">
        {isAuthenticated ? "Go to Dashboard" : "Try tool"} <ArrowRight className="w-3.5 h-3.5" />
      </Link>
    </div>
  );
}

function LanguageBadge({ flag, code, name, active, onClick }) {
  return (
    <button
      onClick={() => onClick(code)}
      className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl border text-[10px] font-black shadow-sm transition-all duration-200 cursor-pointer ${
        active 
          ? 'bg-teal-500 text-white border-teal-500 scale-105' 
          : 'bg-card text-card-foreground border-border hover:bg-muted'
      }`}
    >
      <span>{flag}</span>
      <span>{name}</span>
    </button>
  );
}

function TimelineStep({ num, title, desc, active, onClick }) {
  return (
    <div
      onClick={onClick}
      className={`p-4 border rounded-2xl cursor-pointer transition-all duration-200 text-left ${
        active 
          ? 'bg-card text-card-foreground border-teal-500/40 shadow-sm scale-[1.01]' 
          : 'hover:bg-muted/40 border-transparent text-slate-500'
      }`}
    >
      <div className="flex items-center gap-3">
        <div className={`w-7 h-7 rounded-full font-black flex items-center justify-center text-xs shrink-0 ${
          active ? 'bg-teal-600 text-white shadow' : 'bg-muted text-slate-400'
        }`}>
          {num}
        </div>
        <h3 className="font-bold text-foreground text-xs">{title}</h3>
      </div>
      <p className="text-[11px] text-muted-foreground leading-relaxed font-semibold pl-10 mt-1.5">
        {desc}
      </p>
    </div>
  );
}

// --- Section 5: The Product Simulator Widget ---
function ProductSimulator() {
  const [activeTab, setActiveTab] = useState('symptom'); // 'symptom' | 'ocr' | 'chat'

  // Tab 1 (Symptom check) states
  const [symptomInput, setSymptomInput] = useState('');
  const [symptomScanState, setSymptomScanState] = useState('idle'); // 'idle' | 'loading' | 'done'
  const [symptomScanResult, setSymptomScanResult] = useState(null);

  // Tab 2 (OCR lab) states
  const [ocrScanState, setOcrScanState] = useState('idle'); // 'idle' | 'loading' | 'done'
  const [ocrResult, setOcrResult] = useState(null);

  // Tab 3 (Chat assistant) states
  const [messages, setMessages] = useState([
    { 
      role: 'assistant', 
      text: "Hello! I am MedAssist AI, your clinical reference assistant. I've analyzed your medical parameters history records. How can I help clarify your laboratory trends today?",
      sources: []
    }
  ]);
  const [chatTyping, setChatTyping] = useState(false);
  const [chatInput, setChatInput] = useState('');
  const chatBottomRef = useRef(null);

  // Scroll to bottom of chat
  useEffect(() => {
    if (chatBottomRef.current) {
      chatBottomRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, chatTyping]);

  // Symptom scan simulation template launcher
  const loadSymptomTemplate = (idx) => {
    if (idx === 1) {
      setSymptomInput("Tight chest compression and breathing discomfort. Experiencing a dry cough and fatigue for 2 days, worse when lying down flat.");
    } else if (idx === 2) {
      setSymptomInput("Pounding one-sided migraine headache with sudden blind spots and sensitivity to bright lights. Mild nausea since this morning.");
    } else {
      setSymptomInput("Persistent high fever, shivering, dry throat, runny nose, and severe muscle fatigue for 3 days. Throat feels swollen.");
    }
  };

  const runSymptomCheck = () => {
    if (!symptomInput.trim()) return;
    setSymptomScanState('loading');
    
    setTimeout(() => {
      let resultData = {
        urgency: "Low",
        colorClass: "bg-emerald-50 text-emerald-700 dark:bg-emerald-950/20 dark:text-emerald-400 border-emerald-200/50",
        meterPercent: 25,
        differentials: [
          { name: "Acute Viral Nasopharyngitis", code: "ICD-10 J00", prob: "85%", desc: "Typical common cold pathology with localized throat inflammation." },
          { name: "Influenza / Flu Syndrome", code: "ICD-10 J11.1", prob: "60%", desc: "Systemic viral infection causing fever and muscle pain." }
        ],
        advice: "Ensure high fluid replacement, get sufficient rest, and track temperature. Consult a medical practitioner if symptoms exceed 5 days."
      };

      if (symptomInput.includes("chest") || symptomInput.includes("breathing")) {
        resultData = {
          urgency: "High Severity Risk",
          colorClass: "bg-red-50 text-red-700 dark:bg-red-950/20 dark:text-red-400 border-red-200/50",
          meterPercent: 90,
          differentials: [
            { name: "Pleurisy / Pleural Inflammation", code: "ICD-10 R07.11", prob: "78%", desc: "Inflammation of the chest cavity linings causing breathing pain." },
            { name: "Acute Pericarditis", code: "ICD-10 I30.9", prob: "60%", desc: "Irritation of the heart outer membrane requiring clinical checking." }
          ],
          advice: "Please consult with a licensed doctor or seek emergency evaluation immediately. Do not engage in physical stress."
        };
      } else if (symptomInput.includes("headache") || symptomInput.includes("migraine")) {
        resultData = {
          urgency: "Medium Severity",
          colorClass: "bg-orange-50 text-orange-700 dark:bg-orange-950/20 dark:text-orange-400 border-orange-200/50",
          meterPercent: 55,
          differentials: [
            { name: "Classic Migraine with Aura", code: "ICD-10 G43.10", prob: "88%", desc: "Neurological headaches linked to blind spots and photo-sensitivity." },
            { name: "Tension Headache", code: "ICD-10 G44.20", prob: "50%", desc: "Muscle contraction headache originating in scalp or neck." }
          ],
          advice: "Rest in a darkened, silent room. Restrict computer/screen exposure. Use cool forehead compresses and check hydration."
        };
      }

      setSymptomScanResult(resultData);
      setSymptomScanState('done');
    }, 2000);
  };

  // Lab OCR parser simulation
  const runOcrCheck = (panelType) => {
    setOcrScanState('loading');
    setTimeout(() => {
      let data = [];
      let adviceText = "";

      if (panelType === 'lipid') {
        data = [
          { name: "Total Cholesterol", val: 242, ref: "125 - 200", unit: "mg/dL", status: "Critical", color: "bg-red-500", pct: 85, comm: "Hypercholesterolemia. Elevated plaque risks." },
          { name: "Triglycerides", val: 178, ref: "< 150", unit: "mg/dL", status: "High", color: "bg-amber-500", pct: 68, comm: "Imbalance of active blood fats. Limit simple sugars." },
          { name: "HDL Cholesterol", val: 38, ref: "> 40", unit: "mg/dL", status: "Low", color: "bg-amber-500", pct: 28, comm: "Inadequate protective high-density carrier fats." },
          { name: "LDL Cholesterol", val: 168, ref: "< 100", unit: "mg/dL", status: "Critical", color: "bg-red-500", pct: 82, comm: "Significantly elevated low-density lipoprotein fats." }
        ];
        adviceText = "Severe lipid panel dysregulation. Clinical guidelines advice decreasing saturated fats intake, introducing soluble dietary fiber, and scheduling aerobic checks.";
      } else {
        data = [
          { name: "Fasting Blood Glucose", val: 118, ref: "70 - 99", unit: "mg/dL", status: "High", color: "bg-amber-500", pct: 75, comm: "Mild hyperglycemia. Suggests pre-diabetic threshold check." },
          { name: "Serum Sodium", val: 138, ref: "135 - 145", unit: "mmol/L", status: "Normal", color: "bg-emerald-500", pct: 45, comm: "Standard fluid electrolyte levels balanced." },
          { name: "Serum Creatinine", val: 1.45, ref: "0.60 - 1.20", unit: "mg/dL", status: "Critical", color: "bg-red-500", pct: 88, comm: "Reduced renal filtration indicators. Consult physician." }
        ];
        adviceText = "Elevated glucose (118 mg/dL) and creatinine (1.45 mg/dL). Recommendations involve drinking fluids to check dehydration and repeating a renal panel with eGFR calculation.";
      }

      setOcrResult({ biomarkers: data, advice: adviceText });
      setOcrScanState('done');
    }, 2000);
  };

  // Streaming Text Chat Helper
  const postChatMessage = (promptText) => {
    if (!promptText.trim() || chatTyping) return;
    
    // Add user message
    const updatedMessages = [...messages, { role: 'user', text: promptText, sources: [] }];
    setMessages(updatedMessages);
    setChatInput('');
    setChatTyping(true);

    setTimeout(() => {
      let replyText = "";
      let sourceData = [];

      if (promptText.toLowerCase().includes("glucose") || promptText.includes("118")) {
        replyText = "Fasting glucose at 118 mg/dL is classified as elevated, representing a pre-diabetic range [1]. Guidelines suggest reducing simple sugars, incorporating fiber-rich foods (e.g. oats, beans) [2], and tracking HbA1c levels every 3-6 months. Physical activity (150 min/week) is highly effective [3].";
        sourceData = [
          { label: "ADA Standards of Care 2026", details: "Diabetes screening standards page 45." },
          { label: "CDC Prevention Program Handout", details: "Lifestyle habits & glycemic control bounds." },
          { label: "Endocrine Practice Manual, Ed 9", details: "Pre-diabetes thresholds reference." }
        ];
      } else if (promptText.toLowerCase().includes("cholesterol") || promptText.includes("ldl") || promptText.includes("lipid")) {
        replyText = "An LDL cholesterol level of 168 mg/dL is high [1]. Medical reference charts recommend restricting saturated/trans fats, increasing intake of phytosterols, and maintaining aerobic exercise schedules [2]. If values remain elevated over 3 months, clinical physicians evaluate medical treatments (e.g., statin therapy) [3].";
        sourceData = [
          { label: "ACC/AHA Cholesterol Practice Panel", details: "Lipid therapeutic lifestyle recommendations." },
          { label: "WHO Cardiovascular Risk Guide", details: "Prevention of atherogenesis index guidelines." },
          { label: "NHLBI ATP IV Reference Desk", details: "LDL-C classification boundaries page 88." }
        ];
      } else if (promptText.toLowerCase().includes("creatinine") || promptText.includes("kidney")) {
        replyText = "Creatinine of 1.45 mg/dL is elevated, implying reduced renal clearance [1]. Imbalances can result from temporary dehydration or protein loading, but could show early kidney stress [2]. Standard clinical recommendations avoid NSAID pain relievers, monitor fluid intake, and check calculated eGFR indices [3].";
        sourceData = [
          { label: "KDIGO Kidney Injury Guidelines", details: "Serum markers evaluation standards section 3." },
          { label: "NKF Clinical Primer Reference", details: "Kidney biomarker trends and parameters bounds." },
          { label: "Mayo Labs Renal Reference Catalog", details: "Glomerular clearance reference ranges." }
        ];
      } else {
        replyText = "MedAssist AI can answer inquiries grounded in clinical databases. Please click one of the preset prompts below or inquire about biomarker flags like Glucose, LDL, or Creatinine.";
      }

      setChatTyping(false);
      
      // Implement streaming character by character
      let currentIdx = 0;
      let textBuffer = "";
      
      setMessages(prev => [...prev, { role: 'assistant', text: '', sources: sourceData, streaming: true }]);

      const streamTimer = setInterval(() => {
        textBuffer += replyText.charAt(currentIdx);
        setMessages(prev => {
          const copy = [...prev];
          if (copy.length > 0) {
            copy[copy.length - 1] = {
              ...copy[copy.length - 1],
              text: textBuffer
            };
          }
          return copy;
        });

        currentIdx++;
        if (currentIdx >= replyText.length) {
          clearInterval(streamTimer);
          setMessages(prev => {
            const copy = [...prev];
            if (copy.length > 0) {
              copy[copy.length - 1].streaming = false;
            }
            return copy;
          });
        }
      }, 12);
    }, 1200);
  };

  return (
    <Card className="border-border bg-card text-card-foreground shadow-xl overflow-hidden w-full text-left">
      <CardHeader className="p-0 border-b border-border bg-muted/20">
        <div className="flex border-b border-border">
          <SimulatorTabButton active={activeTab === 'symptom'} label="Symptom Checker" icon={Stethoscope} onClick={() => setActiveTab('symptom')} />
          <SimulatorTabButton active={activeTab === 'ocr'} label="Lab Report Parser" icon={FileText} onClick={() => setActiveTab('ocr')} />
          <SimulatorTabButton active={activeTab === 'chat'} label="Clinical Grounded Chat" icon={MessageSquare} onClick={() => setActiveTab('chat')} />
        </div>
      </CardHeader>
      
      <CardContent className="p-6 min-h-[380px] flex flex-col justify-between">
        <AnimatePresence mode="wait">
          
          {/* TAB 1: Symptom Scanner Simulator */}
          {activeTab === 'symptom' && (
            <motion.div
              key="symptom"
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
              transition={{ duration: 0.25 }}
              className="grid grid-cols-1 md:grid-cols-2 gap-8 items-start"
            >
              {/* Simulator Input */}
              <div className="space-y-4">
                <div>
                  <h3 className="text-xs font-black uppercase tracking-wider text-teal-600">Simulate Symptom Transcribing</h3>
                  <p className="text-[11px] text-muted-foreground mt-0.5 leading-relaxed font-semibold">Select a preset template query or type symptoms to test diagnostic routing.</p>
                </div>
                
                <div className="flex flex-wrap gap-2">
                  <button onClick={() => loadSymptomTemplate(1)} className="text-[10px] px-2.5 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border transition-colors">Cardio Discomfort</button>
                  <button onClick={() => loadSymptomTemplate(2)} className="text-[10px] px-2.5 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border transition-colors">Headache Aura</button>
                  <button onClick={() => loadSymptomTemplate(3)} className="text-[10px] px-2.5 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border transition-colors">Flu Shivering</button>
                </div>

                <textarea
                  placeholder="Describe your health symptoms here..."
                  value={symptomInput}
                  onChange={(e) => setSymptomInput(e.target.value)}
                  className="w-full min-h-24 p-3 border border-border rounded text-xs bg-background focus:ring-1 focus:ring-teal-500 focus:outline-none text-foreground resize-none"
                  disabled={symptomScanState === 'loading'}
                />

                <Button 
                  onClick={runSymptomCheck} 
                  disabled={!symptomInput.trim() || symptomScanState === 'loading'} 
                  className="w-full text-xs font-bold h-10 bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors"
                >
                  {symptomScanState === 'loading' ? 'Running Guideline Engine...' : 'Run Symptom Scan'}
                </Button>
              </div>

              {/* Simulator Output */}
              <div className="space-y-4">
                <h3 className="text-xs font-black uppercase tracking-wider text-teal-600">Diagnostics Output Report</h3>
                <div className="border border-border rounded-2xl p-5 min-h-[180px] bg-muted/20 flex flex-col justify-center relative">
                  
                  {symptomScanState === 'idle' && (
                    <div className="text-center space-y-2">
                      <Stethoscope className="w-8 h-8 text-teal-600/35 mx-auto" />
                      <p className="text-xs text-slate-400 font-bold">Write or load a symptom draft to trigger assessment simulation.</p>
                    </div>
                  )}

                  {symptomScanState === 'loading' && (
                    <div className="flex flex-col items-center space-y-3">
                      <Loader2 className="w-8 h-8 animate-spin text-teal-500" />
                      <p className="text-[11px] text-slate-400 font-bold">Checking vector guidelines datasets...</p>
                    </div>
                  )}

                  {symptomScanState === 'done' && symptomScanResult && (
                    <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="space-y-4">
                      <div className="flex items-center justify-between border-b border-border/40 pb-2">
                        <span className="text-[9px] uppercase tracking-wider text-slate-400 font-black">Urgency Level Assessment</span>
                        <span className={`px-2 py-0.5 rounded text-[9px] font-black border uppercase animate-pulse ${symptomScanResult.colorClass}`}>
                          {symptomScanResult.urgency}
                        </span>
                      </div>
                      
                      {/* Urgency scale bar */}
                      <div className="w-full bg-slate-200 dark:bg-slate-800 h-2 rounded-full overflow-hidden">
                        <div 
                          className="bg-gradient-to-r from-emerald-500 via-amber-500 to-red-500 h-full rounded-full transition-all duration-500" 
                          style={{ width: `${symptomScanResult.meterPercent}%` }}
                        />
                      </div>

                      <div className="space-y-2">
                        <span className="text-[9px] uppercase tracking-wider text-slate-400 font-black block">Differential Pathology Matches</span>
                        <div className="grid grid-cols-2 gap-3">
                          {symptomScanResult.differentials.map((item, idx) => (
                            <div key={idx} className="bg-card border border-border/40 p-2.5 rounded-xl space-y-1">
                              <div className="flex justify-between text-[10px] font-black">
                                <span className="truncate max-w-[120px]">{item.name}</span>
                                <span className="text-teal-600 font-mono">{item.prob}</span>
                              </div>
                              <span className="text-[8px] bg-muted px-1.5 py-0.5 rounded font-mono font-bold text-slate-400">{item.code}</span>
                              <p className="text-[9px] text-muted-foreground leading-normal font-semibold">{item.desc}</p>
                            </div>
                          ))}
                        </div>
                      </div>

                      <div className="border-t border-border/40 pt-2.5 flex items-start gap-1.5 text-[11px] font-semibold text-slate-500 italic">
                        <Info className="w-4 h-4 text-teal-600 shrink-0 mt-0.5" />
                        <span>"{symptomScanResult.advice}"</span>
                      </div>
                    </motion.div>
                  )}
                </div>
              </div>
            </motion.div>
          )}

          {/* TAB 2: Lab OCR Parser Simulator */}
          {activeTab === 'ocr' && (
            <motion.div
              key="ocr"
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
              transition={{ duration: 0.25 }}
              className="grid grid-cols-1 md:grid-cols-2 gap-8 items-start"
            >
              <div className="space-y-4">
                <div>
                  <h3 className="text-xs font-black uppercase tracking-wider text-teal-600">Simulate Lab PDF Intake</h3>
                  <p className="text-[11px] text-muted-foreground mt-0.5 leading-relaxed font-semibold">Select a sample laboratory document block to parse biomarkers structure.</p>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div 
                    onClick={() => runOcrCheck('lipid')} 
                    className={`border-2 border-dashed p-4 rounded-xl cursor-pointer text-center transition-colors bg-card select-none ${
                      ocrScanState === 'loading' ? 'pointer-events-none opacity-50' : 'hover:border-teal-500 hover:bg-muted/30 border-border'
                    }`}
                  >
                    <File className="w-7 h-7 text-teal-600 mx-auto mb-1.5" />
                    <p className="text-xs font-bold">Lipid_Panel_Report.pdf</p>
                    <p className="text-[9px] text-slate-400 mt-0.5">Extract 4 fats biomarkers</p>
                  </div>
                  <div 
                    onClick={() => runOcrCheck('metabolic')} 
                    className={`border-2 border-dashed p-4 rounded-xl cursor-pointer text-center transition-colors bg-card select-none ${
                      ocrScanState === 'loading' ? 'pointer-events-none opacity-50' : 'hover:border-teal-500 hover:bg-muted/30 border-border'
                    }`}
                  >
                    <File className="w-7 h-7 text-teal-600 mx-auto mb-1.5" />
                    <p className="text-xs font-bold">Metabolic_Chem_Scan.pdf</p>
                    <p className="text-[9px] text-slate-400 mt-0.5">Extract Glucose & Creatinine</p>
                  </div>
                </div>

                <Button 
                  onClick={() => runOcrCheck('lipid')} 
                  disabled={ocrScanState === 'loading'} 
                  className="w-full text-xs font-bold h-10 bg-teal-600 hover:bg-teal-700 text-white rounded transition-colors"
                >
                  {ocrScanState === 'loading' ? 'Running Digitizer...' : 'Digitize & Parse Selected Report'}
                </Button>
              </div>

              {/* Simulator Output Table */}
              <div className="space-y-4">
                <h3 className="text-xs font-black uppercase tracking-wider text-teal-600">Structured Biomarkers Registry</h3>
                <div className="border border-border rounded-2xl p-5 min-h-[180px] bg-muted/20 flex flex-col justify-center relative">
                  
                  {ocrScanState === 'idle' && (
                    <div className="text-center space-y-2">
                      <FileText className="w-8 h-8 text-teal-600/35 mx-auto" />
                      <p className="text-xs text-slate-400 font-bold">Select a mock document block on the left to extract tables.</p>
                    </div>
                  )}

                  {ocrScanState === 'loading' && (
                    <div className="flex flex-col items-center space-y-3">
                      <Loader2 className="w-8 h-8 animate-spin text-teal-500" />
                      <p className="text-[11px] text-slate-400 font-bold">Reading OCR coordinates grid...</p>
                    </div>
                  )}

                  {ocrScanState === 'done' && ocrResult && (
                    <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} className="space-y-4">
                      <div className="flex items-center justify-between border-b border-border/40 pb-2">
                        <span className="text-[9px] uppercase tracking-wider text-slate-400 font-black">Extracted Parameters Table</span>
                        <span className="px-1.5 py-0.5 rounded text-[8px] bg-emerald-500/10 text-emerald-500 font-mono font-bold border border-emerald-500/10">Extraction Success</span>
                      </div>

                      <div className="space-y-2 max-h-48 overflow-y-auto pr-1">
                        {ocrResult.biomarkers.map((item, idx) => (
                          <div key={idx} className="flex items-center justify-between py-2 border-b border-border/10 last:border-b-0 text-xs hover:bg-muted/10 px-1.5 rounded-lg transition-colors">
                            <div className="min-w-[120px]">
                              <span className="font-bold block text-foreground leading-none">{item.name}</span>
                              <span className="text-[8px] text-slate-400 font-semibold">{item.comm}</span>
                            </div>
                            <div className="flex items-center gap-3">
                              <span className="font-black text-foreground font-mono">{item.val} <span className="text-[9px] text-slate-400">{item.unit}</span></span>
                              <span className={`px-2 py-0.5 rounded text-[8px] font-black border uppercase ${
                                item.status === 'Normal' ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/20 dark:text-emerald-400 border-emerald-200/40' :
                                item.status === 'High' ? 'bg-amber-50 text-amber-700 dark:bg-amber-950/20 dark:text-amber-400 border-amber-200/40' :
                                'bg-red-50 text-red-700 dark:bg-red-950/20 dark:text-red-400 border-red-200/40'
                              }`}>
                                {item.status}
                              </span>
                            </div>
                          </div>
                        ))}
                      </div>

                      <div className="border-t border-border/40 pt-2.5 flex items-start gap-1.5 text-[11px] font-semibold text-slate-500 italic">
                        <Info className="w-4 h-4 text-teal-600 shrink-0 mt-0.5" />
                        <span>"{ocrResult.advice}"</span>
                      </div>
                    </motion.div>
                  )}
                </div>
              </div>
            </motion.div>
          )}

          {/* TAB 3: Clinical Grounded Chat Simulator */}
          {activeTab === 'chat' && (
            <motion.div
              key="chat"
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
              transition={{ duration: 0.25 }}
              className="flex flex-col h-[320px] justify-between border border-border rounded-2xl bg-muted/20 overflow-hidden"
            >
              {/* Chat Messages Feed */}
              <div className="flex-1 overflow-y-auto p-4 space-y-3">
                {messages.map((msg, idx) => (
                  <div key={idx} className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                    <div className={`rounded-2xl px-4 py-2.5 text-xs max-w-[85%] leading-relaxed ${
                      msg.role === 'user' 
                        ? 'bg-slate-900 text-white dark:bg-slate-800 border border-transparent' 
                        : 'bg-card text-card-foreground border border-border/60 shadow-sm'
                    }`}>
                      <p className="font-semibold">{msg.text}</p>
                      
                      {/* Grounded Citation details list */}
                      {msg.role === 'assistant' && msg.sources && msg.sources.length > 0 && (
                        <div className="mt-3 pt-2.5 border-t border-border/40 space-y-1">
                          <span className="text-[8px] font-black text-slate-400 uppercase tracking-widest block">Grounded Vector Citation Sources</span>
                          <div className="flex flex-wrap gap-1.5 mt-1">
                            {msg.sources.map((src, sIdx) => (
                              <span 
                                key={sIdx}
                                title={src.details} 
                                className="inline-flex items-center gap-1 text-[8px] font-bold bg-muted px-2 py-0.5 rounded-md text-teal-600 border border-border cursor-help"
                              >
                                <BookOpen className="w-2.5 h-2.5" />
                                [{sIdx + 1}] {src.label}
                              </span>
                            ))}
                          </div>
                        </div>
                      )}
                    </div>
                  </div>
                ))}
                
                {chatTyping && (
                  <div className="flex justify-start">
                    <div className="rounded-2xl px-4 py-2.5 text-xs bg-card text-slate-400 border border-border animate-pulse italic flex items-center gap-1.5 font-semibold">
                      <Loader2 className="w-3.5 h-3.5 animate-spin text-teal-600" />
                      Grounded clinical RAG vector checking...
                    </div>
                  </div>
                )}
                <div ref={chatBottomRef} />
              </div>

              {/* Chat Input / Action bar */}
              <div className="p-3 border-t border-border bg-background flex flex-col gap-2">
                <div className="flex gap-2 justify-end overflow-x-auto pb-1 select-none scrollbar-none">
                  <span className="text-[9px] text-slate-400 font-bold shrink-0 self-center hidden sm:inline-block">Inquire Biomarkers:</span>
                  <button 
                    onClick={() => postChatMessage("Explain LDL Cholesterol 168")} 
                    className="text-[9px] px-2 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border cursor-pointer transition-colors"
                    disabled={chatTyping}
                  >
                    "Explain LDL"
                  </button>
                  <button 
                    onClick={() => postChatMessage("Recommendations for Glucose 118")} 
                    className="text-[9px] px-2 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border cursor-pointer transition-colors"
                    disabled={chatTyping}
                  >
                    "Glucose tips"
                  </button>
                  <button 
                    onClick={() => postChatMessage("What does Creatinine 1.45 imply?")} 
                    className="text-[9px] px-2 py-1 rounded bg-muted hover:bg-border/60 text-slate-700 dark:text-slate-300 font-bold border border-border cursor-pointer transition-colors"
                    disabled={chatTyping}
                  >
                    "Explain Creatinine"
                  </button>
                </div>
                
                <div className="flex gap-2">
                  <input 
                    type="text"
                    placeholder="Inquire about clinical biomarkers trends..."
                    value={chatInput}
                    onChange={(e) => setChatInput(e.target.value)}
                    onKeyDown={(e) => { if (e.key === 'Enter') postChatMessage(chatInput); }}
                    className="flex-1 border border-border rounded text-xs px-3 focus:outline-none focus:border-teal-500 bg-background text-foreground"
                    disabled={chatTyping}
                  />
                  <Button 
                    onClick={() => postChatMessage(chatInput)} 
                    disabled={!chatInput.trim() || chatTyping} 
                    size="sm" 
                    className="bg-teal-600 hover:bg-teal-700 text-white font-bold text-xs h-9 rounded transition-colors"
                  >
                    Send
                  </Button>
                </div>
              </div>
            </motion.div>
          )}

        </AnimatePresence>
      </CardContent>
    </Card>
  );
}

function SimulatorTabButton({ active, label, icon: Icon, onClick }) {
  return (
    <button
      onClick={onClick}
      className={`flex-1 py-3.5 px-4 text-xs font-bold flex items-center justify-center gap-1.5 border-r border-border last:border-r-0 transition-all cursor-pointer ${
        active 
          ? 'bg-card text-foreground border-b-2 border-b-teal-500 font-extrabold shadow-sm' 
          : 'text-slate-500 hover:bg-muted/50'
      }`}
    >
      <Icon className="w-4 h-4 shrink-0 text-teal-600" />
      <span className="hidden sm:inline-block">{label}</span>
    </button>
  );
}

// --- Section 7: Testimonials Carousel Subcomponent ---
function TestimonialsCarousel() {
  const reviews = [
    { 
      name: 'Dr. Sarah Jenkins, MD', 
      location: 'Boston Clinical Center', 
      text: 'The OCR extraction accuracy for complex blood panels is outstanding. MedAssist AI structured our hematology metrics and flagged out-of-bounds anomalies in seconds. Highly useful clinical screening references helper.', 
      stars: 5 
    },
    { 
      name: 'Marcus Miller', 
      location: 'San Francisco, CA', 
      text: 'The HIPAA compliant encryption and clinical safety disclaimer logs give me peace of mind when analyzing my lipid scores history. Auto daily resets of medication checklists keep me on track.', 
      stars: 5 
    },
    { 
      name: 'Elena Rostova', 
      location: 'Munich, DE', 
      text: 'Excellent multilingual capability. I translated my general doctor instructions and symptom scan results to my native language effortlessly. SSE streaming chat is responsive and grounded in safety guidelines.', 
      stars: 5 
    },
  ];

  const [activeIdx, setActiveIdx] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setActiveIdx((prev) => (prev + 1) % reviews.length);
    }, 4500);
    return () => clearInterval(timer);
  }, [reviews.length]);

  return (
    <div className="max-w-xl mx-auto relative min-h-56 flex flex-col justify-between items-center py-4 select-none">
      <AnimatePresence mode="wait">
        <motion.div
          key={activeIdx}
          initial={{ opacity: 0, x: 15 }}
          animate={{ opacity: 1, x: 0 }}
          exit={{ opacity: 0, x: -15 }}
          transition={{ duration: 0.3 }}
          className="bg-card text-card-foreground border border-border p-8 rounded-2xl shadow-sm text-center w-full relative"
        >
          <div className="flex justify-center gap-1.5 text-amber-500 mb-4">
            {[...Array(reviews[activeIdx].stars)].map((_, i) => (
              <Star key={i} className="w-4.5 h-4.5 fill-current" />
            ))}
          </div>
          <p className="text-xs font-bold leading-relaxed text-slate-600 dark:text-slate-300 italic mb-6">
            "{reviews[activeIdx].text}"
          </p>
          <p className="text-[11px] font-black text-teal-600 dark:text-teal-400 uppercase tracking-wider">{reviews[activeIdx].name}</p>
          <p className="text-[9px] text-slate-400 font-bold mt-0.5">{reviews[activeIdx].location}</p>
        </motion.div>
      </AnimatePresence>

      <div className="flex gap-2 mt-6">
        {reviews.map((_, idx) => (
          <button
            key={idx}
            onClick={() => setActiveIdx(idx)}
            className={`w-2.5 h-2.5 rounded-full transition-all duration-300 cursor-pointer ${
              activeIdx === idx ? 'bg-teal-600 w-5' : 'bg-slate-200 dark:bg-slate-800'
            }`}
          />
        ))}
      </div>
    </div>
  );
}

// --- Section 8: Mock Biomarker Row Subcomponent ---
function MockBiomarkerRow({ name, value, unit, percentage, status, color, desc }) {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center justify-between py-3.5 border-b border-border/40 last:border-0 hover:bg-muted/10 px-2 rounded-xl transition-all duration-250">
      <div className="min-w-[240px] max-w-sm">
        <h4 className="font-bold text-xs text-foreground flex items-center gap-1.5">{name}</h4>
        <span className="text-[9px] text-slate-400 block font-semibold mt-0.5 leading-normal">{desc}</span>
      </div>
      <div className="flex items-center justify-between sm:justify-end flex-1 gap-6 mt-2 sm:mt-0">
        <span className="text-xs font-black text-foreground font-mono">{value} {unit}</span>
        
        {/* Progress scale */}
        <div className="w-36 bg-muted h-1.5 rounded-full overflow-hidden hidden sm:block">
          <motion.div
            initial={{ width: 0 }}
            whileInView={{ width: `${percentage}%` }}
            viewport={{ once: true }}
            transition={{ duration: 1.2, ease: "easeOut" }}
            className={`h-full rounded-full ${color}`}
          />
        </div>

        <span className={`px-2.5 py-0.5 rounded text-[8px] font-black border border-border uppercase shadow-sm ${
          status === 'Normal' ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/20 dark:text-emerald-400' :
          status === 'High' ? 'bg-amber-50 text-amber-700 dark:bg-amber-950/20 dark:text-amber-400' :
          'bg-red-50 text-red-700 dark:bg-red-950/20 dark:text-red-400'
        }`}>
          {status}
        </span>
      </div>
    </div>
  );
}

// --- Section 10: FAQ Accordion Subcomponent ---
function FaqAccordion() {
  const faqs = [
    {
      q: "Is MedAssist AI HIPAA compliant?",
      a: "Yes. All diagnostic metrics, uploaded lab reports, and chat transcripts are stored using AES-256 databases encryption. We employ strict access controls, session timeouts, and auditing logs to adhere to HIPAA security standards."
    },
    {
      q: "How does the RAG grounding system work?",
      a: "Retrieval-Augmented Generation (RAG) intercepts user questions, retrieves matching embeddings chunks from local vectors database containing verified medical manuals, and prepends them as context to Mistral cloud models. This guarantees grounded, citation-backed answers."
    },
    {
      q: "What file formats does the lab report OCR support?",
      a: "The lab report parser supports PDF files, PNG images, and JPG/JPEG uploads. EasyOCR parses document layouts, extracts text blocks, and structures them into biomarker tables."
    },
    {
      q: "Can I purge my diagnostic history logs?",
      a: "Yes. In the Settings page, we provide data purge controls that permanently delete all your symptom check scans, parsed biomarkers, notifications, and chat records from the MySQL database."
    },
    {
      q: "Is this platform a replacement for a doctor?",
      a: "No. MedAssist AI is a clinical reference and tracking assistant. All suggestions and diagnostic assessments are for informational and coordination purposes. Patients should always consult a licensed doctor for formal treatment."
    },
    {
      q: "What languages are currently supported?",
      a: "We support seven global languages: English (EN), Hindi (HI), Telugu (TE), Arabic (AR), Spanish (ES), French (FR), and German (DE)."
    }
  ];

  return (
    <div className="space-y-4">
      {faqs.map((faq, idx) => (
        <FaqItem key={idx} question={faq.q} answer={faq.a} />
      ))}
    </div>
  );
}

function FaqItem({ question, answer }) {
  const [isOpen, setIsOpen] = useState(false);

  return (
    <div className="border border-border bg-card text-card-foreground rounded-2xl overflow-hidden transition-all duration-200">
      <button
        onClick={() => setIsOpen(!isOpen)}
        className="w-full p-4 flex items-center justify-between text-left cursor-pointer hover:bg-muted/30"
      >
        <span className="text-xs font-bold text-foreground">{question}</span>
        <ChevronDown className={`w-4 h-4 text-slate-400 shrink-0 transition-transform duration-200 ${isOpen ? 'rotate-180' : ''}`} />
      </button>
      
      <AnimatePresence initial={false}>
        {isOpen && (
          <motion.div
            initial={{ height: 0 }}
            animate={{ height: "auto" }}
            exit={{ height: 0 }}
            transition={{ duration: 0.2 }}
            className="overflow-hidden"
          >
            <div className="p-4 pt-0 border-t border-border/50 text-xs text-muted-foreground leading-relaxed font-semibold">
              {answer}
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
