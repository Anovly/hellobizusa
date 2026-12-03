import React from 'react';
import { PERSONA } from '../lib/persona.js';

/** One message from AI Support, with its picture beside it. */
export function BotMsg({ children, typing }) {
  return (
    <div className="msg-row bot">
      <img className="analyst-avatar sm" src={PERSONA.photo} alt="" />
      {typing ? <div className="msg bot typing" aria-label={`${PERSONA.name} is typing`}><span /><span /><span /></div>
        : <div className="msg bot"><span className="visually-hidden">{PERSONA.name}: </span>{children}</div>}
    </div>
  );
}

/** Picture with a green "online" dot, for chat headers. */
export function PersonaAvatar() {
  return <span className="analyst-avatar lg"><img src={PERSONA.photo} alt="" /><span className="online-dot" aria-hidden="true" /></span>;
}
