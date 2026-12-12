// Page headers for diverse-owned groups (Directory → Diverse-owned → a group).
// To change a picture: put the new file in frontend/public/banners/ under a NEW file name
// (browsers keep old pictures for a while), then change `image` below and redeploy the website.
// To add a header for another group, copy the Habesha block and use the group's exact name
// from the Diverse-owned menu (for example 'Black-owned').
//
// image          picture on the right side of the header (a wide picture works best)
// imagePosition  which part of the picture stays in view when it is cropped (CSS object-position)
// alt            short description of the picture for screen readers
// eyebrow        small line above the heading
// title          the heading
// titleAmharic   optional second heading in Amharic, shown under the title and before the city
// text           one or two sentences under the heading
// background     header colour; the drawing takes on this colour and fades into it
// stripe         optional thin coloured band along the bottom (list of colours, left to right); remove to hide
// eyebrowColor   colour of the small line above the heading
// amharicColor   colour of the Amharic heading

export const GROUP_BANNERS = {
  'Habesha-owned': {
    image: '/banners/habesha-coffee-set.jpg',
    imagePosition: '50% 40%',
    alt: 'Drawing of a Habesha coffee ceremony: a jebena, small cups, popcorn and injera on woven baskets',
    eyebrow: 'Ethiopian & Eritrean',
    title: 'Habesha-owned businesses',
    titleAmharic: 'የሐበሻ ንግዶች',
    text: 'Restaurants, markets, coffee and services from our community, all in one place.',
    background: '#F5F2EA',          // warm gold
     },
};

// Other picture already in public/banners/, ready to swap in:
//   '/banners/habesha-coffee-pouring.jpg'   (two drawings of a woman serving coffee; use imagePosition '0% 30%')
