import { useState } from 'react'
import Navbar from './components/Navbar'
import Hero from './components/Hero'
import FeatureBar from './components/FeatureBar'
import Converter from './components/Converter'
import Modes from './components/Modes'
import HowItWorks from './components/HowItWorks'
import Faq from './components/Faq'
import Footer from './components/Footer'
import HoloHero from './components/HoloHero'

export default function App() {
  const [mode, setMode] = useState('8d')
  return (
    <>
      <Navbar />
      <main>
        {/* <Hero /> */}
        <HoloHero  />
        <FeatureBar />
        <Converter mode={mode} setMode={setMode} />
        <Modes onSelect={setMode} />
        <HowItWorks />
        <Faq />
      </main>
      <Footer />
    </>
  )
}
