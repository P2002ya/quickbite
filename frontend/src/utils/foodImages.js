const PLACEHOLDER_FOOD_IMAGE = '/images/food/dish-placeholder.svg'

// Explicit normalized dish-title to verified local photo mapping.
// Avoid loose substring matching so unrelated dishes never inherit wrong photos.
const EXACT_DISH_IMAGE_MAP = {
  'paneer butter masala': '/images/food/paneer-butter-masala.jpg',
  'dal makhani': '/images/food/dal-makhani.jpg',
  'butter chicken': '/images/food/butter-chicken.jpg',
  'tandoori paneer tikka': '/images/food/paneer-tikka.jpg',
  'smoky tandoori chicken': '/images/food/tandoori-chicken.jpg',
  'garlic butter naan': '/images/food/garlic-naan.jpg',
  'jeera basmati rice': '/images/food/jeera-rice.jpg',
  'punjabi samosa duo': '/images/food/samosa.jpg',
  'mango kesar lassi': '/images/food/mango-lassi.jpg',
  'kesar rasmalai': '/images/food/rasmalai.jpg',
  'hyderabadi chicken dum biryani': '/images/food/chicken-biryani.jpg',
  'nizami mutton biryani': '/images/food/mutton-biryani.jpg',
  'subz handi biryani': '/images/food/veg-biryani.jpg',
  'egg masala biryani': '/images/food/egg-biryani.jpg',
  'charcoal seekh kebab': '/images/food/seekh-kebab.jpg',
  'hara bhara veg kebab': '/images/food/hara-bhara-kebab.jpg',
  'kashmiri rogan josh': '/images/food/rogan-josh.jpg',
  'jackfruit dum biryani': '/images/food/jackfruit-biryani.jpg',
  'royal veg biryani thali': '/images/food/veg-thali.jpg',
  'mint jeera chaas': '/images/food/chaas.jpg',
  'classic margherita pizza': '/images/food/margherita-pizza.jpg',
  'smoky chicken pepperoni pizza': '/images/food/pepperoni-pizza.jpg',
  'paneer makhani pizza': '/images/food/paneer-makhani-pizza.jpg',
  'truffle mushroom cheese pizza': '/images/food/mushroom-pizza.jpg',
  'creamy alfredo penne pasta': '/images/food/alfredo-pasta.jpg',
  'spicy penne arrabbiata pasta': '/images/food/arrabbiata-pasta.jpg',
  'spicy arrabbiata chicken pasta': '/images/food/arrabbiata-pasta.jpg',
  'cheese garlic breadsticks': '/images/food/garlic-breadsticks.jpg',
  'cheesy garlic flatbread': '/images/food/garlic-bread.jpg',
  'crispy salted french fries': '/images/food/masala-fries.jpg',
  'peri peri masala fries': '/images/food/masala-fries.jpg',
  'malai broccoli tandoor': '/images/food/dish-placeholder.svg',
  'warm choco lava cake': '/images/food/choco-lava-cake.jpg',
  'iced mocha cold coffee': '/images/food/cold-coffee.jpg',
  'bengaluru masala dosa': '/images/food/masala-dosa.jpg',
  'idli & medu vada combo': '/images/food/idli-vada.jpg',
  'steamed idli vada combo': '/images/food/idli-vada.jpg',
  'crispy medu vada duo': '/images/food/medu-vada.jpg',
  'mangalorean ghee roast chicken': '/images/food/ghee-roast-chicken.jpg',
  'veg kurma & appam': '/images/food/appam-stew.jpg',
  'malabar fish curry bowl': '/images/food/fish-curry.jpg',
  'curd rice tempered': '/images/food/curd-rice.jpg',
  'south indian filter coffee': '/images/food/filter-coffee.jpg',
  'coastal kokum sherbet': '/images/food/kokum-drink.jpg',
  'kokum jeera cooler': '/images/food/kokum-drink.jpg',
  'neer dosa prawn curry': '/images/food/prawn-curry.jpg',
  'coastal prawn curry': '/images/food/prawn-curry.jpg',
  'puneri veg special thali': '/images/food/veg-thali.jpg',
  'deccan royal veg thali': '/images/food/veg-thali.jpg',
  'kaju paneer masala': '/images/food/kaju-paneer.jpg',
  'kaju paneer handi': '/images/food/kaju-paneer.jpg',
  'green peas pulao': '/images/food/peas-pulao.jpg',
  'deccan veg tawa pulao': '/images/food/tawa-pulao.jpg',
  'bombay tawa pulao': '/images/food/tawa-pulao.jpg',
  'deccan chicken fry biryani': '/images/food/chicken-biryani.jpg',
  'puneri misal pav': '/images/food/misal-pav.jpg',
  'kolhapuri misal pav': '/images/food/misal-pav.jpg',
  'amul butter pav bhaji': '/images/food/pav-bhaji.jpg',
  'mumbai butter pav bhaji': '/images/food/pav-bhaji.jpg',
  'mumbai vada pav': '/images/food/vada-pav.jpg',
  'jowar bhakri pair': '/images/food/jowar-bhakri.jpg',
  'jowar bhakri pithla meal': '/images/food/jowar-bhakri.jpg',
  'crispy kanda bhajiya': '/images/food/onion-pakoda.jpg',
  'crispy onion pakoda': '/images/food/onion-pakoda.jpg',
  'hot gulab jamun (2 pcs)': '/images/food/gulab-jamun.jpg',
  'khoya gulab jamun': '/images/food/gulab-jamun.jpg',
  'shahi tukda': '/images/food/shahi-tukda.jpg',
  'shahi rabri tukda': '/images/food/shahi-tukda.jpg',
  'puran poli with ghee': '/images/food/puran-poli.jpg',
  'warm puran poli & ghee': '/images/food/puran-poli.jpg',
  'ghee masala dosa': '/images/food/masala-dosa.jpg',
  'paneer tikka platter': '/images/food/paneer-tikka.jpg',
  'tandoori chicken half': '/images/food/tandoori-chicken.jpg',
  'sweet mango lassi': '/images/food/mango-lassi.jpg',
  'saffron rasmalai': '/images/food/rasmalai.jpg',
  'truffle mushroom artisan pizza': '/images/food/mushroom-pizza.jpg',
  'subz paneer dum biryani': '/images/food/veg-biryani.jpg',
  'egg dum biryani': '/images/food/egg-biryani.jpg',
  'chicken seekh kebab': '/images/food/seekh-kebab.jpg',
  'chicken rogan josh': '/images/food/rogan-josh.jpg',
  'awadhi jackfruit biryani': '/images/food/jackfruit-biryani.jpg',
  'maharashtrian kanda poha': '/images/food/kanda-poha.jpg',
  'vegetable rava upma': '/images/food/rava-upma.jpg',
  'spiced masala chai': '/images/food/masala-chai.jpg',
  'adrak elaichi chai': '/images/food/ginger-tea.jpg',
}

function normalizeText(value) {
  return String(value || '')
    .trim()
    .toLowerCase()
    .replace(/\s+/g, ' ')
}

export function getFoodItemImage(foodItem) {
  const providedUrl = String(foodItem?.imageUrl || '').trim()
  if (
    providedUrl.startsWith('/images/food/') ||
    providedUrl.startsWith('http://') ||
    providedUrl.startsWith('https://')
  ) {
    return providedUrl
  }

  const exact = EXACT_DISH_IMAGE_MAP[normalizeText(foodItem?.name)]
  return exact || PLACEHOLDER_FOOD_IMAGE
}

export function getFallbackFoodImage() {
  return PLACEHOLDER_FOOD_IMAGE
}
