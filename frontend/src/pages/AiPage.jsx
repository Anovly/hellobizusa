import React from 'react';
import Hero from '../components/Hero.jsx';
import { AssistantPanel } from '../components/Assistant.jsx';
import { useTitle } from '../lib/format.js';

export default function AiPage() {
  useTitle('AI guide');
  return (
    <>
      <Hero compact eyebrow="AI guide" title="Ask about any local business"><p className="lead mb-0">Answers come only from businesses in our directory, so every recommendation is real.</p></Hero>
      <div className="container py-5" style={{ maxWidth: 860 }}><AssistantPanel height={460} /></div>
    </>
  );
}
