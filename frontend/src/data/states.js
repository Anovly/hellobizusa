// State data for HelloBizUSA: names, nicknames, theme colors, cities and photos.
// Only states with live === true have listings today.

export const STATE_LIST = [
    ['AL','Alabama','Yellowhammer State','Flag_of_Alabama.svg','#B22234','#F2C14E','hills'],
    ['AK','Alaska','The Last Frontier','Flag_of_Alaska.svg','#0F204B','#FFB612','mountains'],
    ['AZ','Arizona','Grand Canyon State','Flag_of_Arizona.svg','#E8572A','#F4B23E','mountains'],
    ['AR','Arkansas','Natural State','Flag_of_Arkansas.svg','#BF0A30','#4A7FD6','hills'],
    ['CA','California','Golden State','Flag_of_California.svg','#B22234','#E0A526','waves'],
    ['CO','Colorado','Centennial State','Flag_of_Colorado.svg','#1D4E9E','#FFD100','mountains'],
    ['CT','Connecticut','Constitution State','Flag_of_Connecticut.svg','#0D3C8C','#D4AF37','hills'],
    ['DE','Delaware','First State','Flag_of_Delaware.svg','#2A5DA8','#E5C07B','waves'],
    ['DC','Washington, DC',"Nation's Capital",'Flag_of_Washington,_D.C..svg','#C8102E','#E8B84A','hills'],
    ['FL','Florida','Sunshine State','Flag_of_Florida.svg','#F5851F','#FFC94A','waves'],
    ['GA','Georgia','Peach State','Flag_of_Georgia_(U.S._state).svg','#E76F51','#F4A261','hills'],
    ['HI','Hawaii','Aloha State','Flag_of_Hawaii.svg','#C8102E','#2E6FD6','waves'],
    ['ID','Idaho','Gem State','Flag_of_Idaho.svg','#1D4E9E','#F2C14E','mountains'],
    ['IL','Illinois','Prairie State','Flag_of_Illinois.svg','#1F3B73','#D9A520','plains'],
    ['IN','Indiana','Hoosier State','Flag_of_Indiana.svg','#1B3F9E','#FFD100','plains'],
    ['IA','Iowa','Hawkeye State','Flag_of_Iowa.svg','#C8102E','#2E5FC2','plains'],
    ['KS','Kansas','Sunflower State','Flag_of_Kansas.svg','#1B3A7A','#FFC72C','plains'],
    ['KY','Kentucky','Bluegrass State','Flag_of_Kentucky.svg','#1B3A7A','#E0B23A','hills'],
    ['LA','Louisiana','Pelican State','Flag_of_Louisiana.svg','#1B3F9E','#E8B84A','waves'],
    ['ME','Maine','Pine Tree State','Flag_of_Maine.svg','#1E5631','#2E6FD6','waves'],
    ['MD','Maryland','Old Line State','Flag_of_Maryland.svg','#C8102E','#FFD200','waves'],
    ['MA','Massachusetts','Bay State','Flag_of_Massachusetts.svg','#0B3C8C','#E8B84A','waves'],
    ['MI','Michigan','Great Lakes State','Flag_of_Michigan.svg','#1B3F9E','#F2C14E','waves'],
    ['MN','Minnesota','North Star State','Flag_of_Minnesota.svg','#0A2D5C','#52C9E8','hills'],
    ['MS','Mississippi','Magnolia State','Flag_of_Mississippi.svg','#BF0A30','#FFD200','hills'],
    ['MO','Missouri','Show-Me State','Flag_of_Missouri.svg','#BF0A30','#2E5FC2','hills'],
    ['MT','Montana','Treasure State','Flag_of_Montana.svg','#1B3F9E','#F2C14E','mountains'],
    ['NE','Nebraska','Cornhusker State','Flag_of_Nebraska.svg','#1B3A7A','#E8B84A','plains'],
    ['NV','Nevada','Silver State','Flag_of_Nevada.svg','#1F4FB8','#B8BCC4','mountains'],
    ['NH','New Hampshire','Granite State','Flag_of_New_Hampshire.svg','#1B3F9E','#E8B84A','mountains'],
    ['NJ','New Jersey','Garden State','Flag_of_New_Jersey.svg','#1B4B9C','#E7C27A','waves'],
    ['NM','New Mexico','Land of Enchantment','Flag_of_New_Mexico.svg','#BF0A30','#FFD700','mountains'],
    ['NY','New York','Empire State','Flag_of_New_York.svg','#1B3F9E','#E0A526','hills'],
    ['NC','North Carolina','Tar Heel State','Flag_of_North_Carolina.svg','#BF0A30','#2E5FC2','hills'],
    ['ND','North Dakota','Peace Garden State','Flag_of_North_Dakota.svg','#1B3A8C','#E8B84A','plains'],
    ['OH','Ohio','Buckeye State','Flag_of_Ohio.svg','#BF0A30','#2E5FC2','plains'],
    ['OK','Oklahoma','Sooner State','Flag_of_Oklahoma.svg','#2B6CB0','#E8B84A','plains'],
    ['OR','Oregon','Beaver State','Flag_of_Oregon.svg','#1B3F9E','#FFD100','mountains'],
    ['PA','Pennsylvania','Keystone State','Flag_of_Pennsylvania.svg','#1B3F9E','#E8B84A','hills'],
    ['RI','Rhode Island','Ocean State','Flag_of_Rhode_Island.svg','#1F4E9C','#D4AF37','waves'],
    ['SC','South Carolina','Palmetto State','Flag_of_South_Carolina.svg','#1B3A6B','#6FA8DC','waves'],
    ['SD','South Dakota','Mount Rushmore State','Flag_of_South_Dakota.svg','#1C5FAB','#F2C14E','plains'],
    ['TN','Tennessee','Volunteer State','Flag_of_Tennessee.svg','#C8102E','#2E5FC2','hills'],
    ['TX','Texas','Lone Star State','Flag_of_Texas.svg','#BF0A30','#2E5FC2','plains'],
    ['UT','Utah','Beehive State','Flag_of_Utah.svg','#1E4A9C','#E8B84A','mountains'],
    ['VT','Vermont','Green Mountain State','Flag_of_Vermont.svg','#2E7D32','#2E5FC2','mountains'],
    ['VA','Virginia','Old Dominion','Flag_of_Virginia.svg','#1B3F9E','#E8B84A','hills'],
    ['WA','Washington','Evergreen State','Flag_of_Washington.svg','#00843D','#FFD100','mountains'],
    ['WV','West Virginia','Mountain State','Flag_of_West_Virginia.svg','#1B3F9E','#E8B84A','mountains'],
    ['WI','Wisconsin','Badger State','Flag_of_Wisconsin.svg','#1B3F9E','#E8B84A','hills'],
    ['WY','Wyoming','Equality State','Flag_of_Wyoming.svg','#1B3A8C','#BF0A30','mountains']
  ];
  // Hand-tuned themes for the first launch states

const OVERRIDES = {
    AZ:{live:true, city:'Phoenix', dark:'#B83E17', tint:'#FFF6EC',
        hero:'linear-gradient(180deg,#2B1B3D 0%,#7A2E3A 45%,#E8572A 80%,#F4B23E 100%)'},
    GA:{city:'Atlanta', hero:'linear-gradient(180deg,#1E3A47 0%,#2A6F6B 45%,#E76F51 82%,#F4A261 100%)', tint:'#FFF4EC'},
    TX:{city:'Houston', hero:'linear-gradient(180deg,#00205B 0%,#1B3A7A 45%,#BF0A30 85%,#E0475E 100%)', tint:'#FFF5F6'},
    FL:{city:'Miami', hero:'linear-gradient(180deg,#0B4F6C 0%,#01A7A3 50%,#F5851F 86%,#FFC94A 100%)', tint:'#F0FBFA'},
    DC:{city:'Washington', hero:'linear-gradient(180deg,#1B1A2E 0%,#3A3D5C 50%,#C8102E 90%,#E0475E 100%)', tint:'#F7F7FA'}
  };

export function shade(hex, amt) { // amt -1..1 (negative = darker, positive = lighter)
  const n = parseInt(hex.slice(1), 16); const r = n >> 16, g = (n >> 8) & 255, b = n & 255;
  const f = c => Math.round(amt < 0 ? c * (1 + amt) : c + (255 - c) * amt);
  return '#' + [f(r), f(g), f(b)].map(v => v.toString(16).padStart(2, '0')).join('');
}

export const CAPITALS = {AL:'Montgomery',AK:'Juneau',AZ:'Phoenix',AR:'Little Rock',CA:'Sacramento',CO:'Denver',CT:'Hartford',DE:'Dover',DC:'Washington',FL:'Tallahassee',GA:'Atlanta',HI:'Honolulu',ID:'Boise',IL:'Springfield',IN:'Indianapolis',IA:'Des Moines',KS:'Topeka',KY:'Frankfort',LA:'Baton Rouge',ME:'Augusta',MD:'Annapolis',MA:'Boston',MI:'Lansing',MN:'Saint Paul',MS:'Jackson',MO:'Jefferson City',MT:'Helena',NE:'Lincoln',NV:'Carson City',NH:'Concord',NJ:'Trenton',NM:'Santa Fe',NY:'Albany',NC:'Raleigh',ND:'Bismarck',OH:'Columbus',OK:'Oklahoma City',OR:'Salem',PA:'Harrisburg',RI:'Providence',SC:'Columbia',SD:'Pierre',TN:'Nashville',TX:'Austin',UT:'Salt Lake City',VT:'Montpelier',VA:'Richmond',WA:'Olympia',WV:'Charleston',WI:'Madison',WY:'Cheyenne'};

export const TOP_CITIES = {AL:'Birmingham|Montgomery|Huntsville|Mobile',AK:'Anchorage|Fairbanks|Juneau',AZ:'Phoenix|Chandler|Mesa|Scottsdale|Tucson',
    AR:'Little Rock|Fayetteville|Fort Smith',CA:'Los Angeles|San Diego|San Jose|San Francisco|Sacramento',CO:'Denver|Colorado Springs|Aurora|Boulder',
    CT:'Hartford|New Haven|Stamford|Bridgeport',DE:'Wilmington|Dover|Newark',DC:'Washington',FL:'Miami|Orlando|Tampa|Jacksonville',
    GA:'Atlanta|Savannah|Augusta|Columbus',HI:'Honolulu|Hilo|Kailua',ID:'Boise|Meridian|Idaho Falls',IL:'Chicago|Aurora|Naperville|Springfield',
    IN:'Indianapolis|Fort Wayne|Evansville',IA:'Des Moines|Cedar Rapids|Davenport',KS:'Wichita|Overland Park|Kansas City|Topeka',
    KY:'Louisville|Lexington|Bowling Green',LA:'New Orleans|Baton Rouge|Shreveport|Lafayette',ME:'Portland|Bangor|Augusta',
    MD:'Baltimore|Annapolis|Silver Spring|Frederick',MA:'Boston|Worcester|Springfield|Cambridge',MI:'Detroit|Grand Rapids|Ann Arbor|Lansing',
    MN:'Minneapolis|Saint Paul|Rochester|Duluth',MS:'Jackson|Gulfport|Hattiesburg',MO:'Kansas City|St. Louis|Springfield|Columbia',
    MT:'Billings|Missoula|Bozeman|Helena',NE:'Omaha|Lincoln|Grand Island',NV:'Las Vegas|Henderson|Reno|Carson City',
    NH:'Manchester|Nashua|Concord',NJ:'Newark|Jersey City|Paterson|Trenton',NM:'Albuquerque|Santa Fe|Las Cruces',
    NY:'New York City|Buffalo|Rochester|Albany',NC:'Charlotte|Raleigh|Durham|Greensboro',ND:'Fargo|Bismarck|Grand Forks',
    OH:'Columbus|Cleveland|Cincinnati|Toledo',OK:'Oklahoma City|Tulsa|Norman',OR:'Portland|Eugene|Salem|Bend',
    PA:'Philadelphia|Pittsburgh|Allentown|Harrisburg',RI:'Providence|Warwick|Newport',SC:'Charleston|Columbia|Greenville|Myrtle Beach',
    SD:'Sioux Falls|Rapid City|Pierre',TN:'Nashville|Memphis|Knoxville|Chattanooga',TX:'Houston|Dallas|San Antonio|Austin|Fort Worth',
    UT:'Salt Lake City|Provo|Ogden|St. George',VT:'Burlington|Montpelier|Rutland',VA:'Virginia Beach|Richmond|Norfolk|Arlington',
    WA:'Seattle|Spokane|Tacoma|Bellevue',WV:'Charleston|Huntington|Morgantown',WI:'Milwaukee|Madison|Green Bay',WY:'Cheyenne|Casper|Jackson'};

/** Photos you supplied (public/photos/XX.jpg). Every other state uses the drawn skyline. */
export const PHOTO_CAPTIONS = {"AZ": "Phoenix, AZ", "NY": "New York City, NY", "TX": "Dallas, TX", "CO": "Denver, CO", "WA": "Seattle, WA", "DC": "Washington, DC", "GA": "Atlanta, GA", "AL": "Birmingham, AL", "NC": "Charlotte, NC", "CA": "Los Angeles, CA", "NJ": "Jersey City, NJ", "DE": "Wilmington, DE", "MA": "Boston, MA", "MI": "Lansing, MI", "AK": "Juneau, AK", "AR": "Little Rock, AR", "CT": "Hartford, CT", "FL": "Tallahassee, FL", "HI": "Honolulu, HI", "ID": "Boise, ID", "IN": "Indianapolis, IN", "IA": "Des Moines, IA", "KY": "Frankfort, KY", "LA": "Baton Rouge, LA", "ME": "Augusta, ME", "MD": "Annapolis, MD", "WY": "Cheyenne, WY", "MS": "Jackson, MS", "MO": "Jefferson City, MO", "MT": "Helena, MT", "NE": "Lincoln, NE", "NV": "Carson City, NV", "NM": "Santa Fe, NM", "ND": "Bismarck, ND", "OH": "Columbus, OH", "OK": "Oklahoma City, OK", "OR": "Salem, OR", "PA": "Harrisburg, PA", "RI": "Providence, RI", "SC": "Columbia, SC", "SD": "Pierre, SD", "VT": "Montpelier, VT", "VA": "Richmond, VA", "WI": "Madison, WI"};

export const STATES = {};
STATE_LIST.forEach(([code, name, nick, , sun, gold, ridge]) => {
  STATES[code] = Object.assign({
    code, name, nick, sun, gold, ridge, live: false, city: '',
    dark: shade(sun, -0.25), tint: shade(gold, 0.88),
    hero: `linear-gradient(180deg,${shade(sun, -0.6)} 0%,${shade(sun, -0.3)} 45%,${sun} 82%,${gold} 100%)`
  }, OVERRIDES[code] || {});
  const list = (TOP_CITIES[code] || '').split('|').filter(Boolean);
  STATES[code].cities = list.map(c => ({ name: c, live: STATES[code].live && c === STATES[code].city }));
});

export const STATE_CODES = Object.keys(STATES);
export const stateLabel = code => `${STATES[code].name} – ${STATES[code].nick}`;
export const placeName = (code, city) => city || (code === 'DC' ? 'DC' : STATES[code].name);
export const flagUrl = code => code === 'DC' ? '/flags/DC.svg' : `/flags/${code}.png`;
export const photoUrl = code => PHOTO_CAPTIONS[code] ? `/photos/${code}.jpg` : null;
