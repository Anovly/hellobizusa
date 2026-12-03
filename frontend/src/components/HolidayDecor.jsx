import React from 'react';

/** Main page: pine garland across the top. */
export function HolidayGarland() {
  return <div className="holiday-garland" aria-hidden="true" />;
}

/** Main page: three hanging ornaments on the right of the title. */
export function HolidayOrnaments() {
  return <img className="holiday-ornaments" src="/seasons/holiday/ornaments.svg" alt="" aria-hidden="true" />;
}

/** City and town pages: holly sprig plus a small greeting. */
export function HolidayCityDecor() {
  return (
    <>
      <img className="holiday-holly" src="/seasons/holiday/holly.svg" alt="" aria-hidden="true" />
      <div><div className="holiday-tag"><i className="bi bi-snow" aria-hidden="true" />Happy holidays from local owners</div></div>
    </>
  );
}
