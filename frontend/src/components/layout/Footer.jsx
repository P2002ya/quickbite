
function Footer() {
  const currentYear = new Date().getFullYear()

  return (
    <footer className="bg-dark text-light mt-auto">
      <div className="container py-4">

        <div className="row gy-4">

          {/* QuickBite branding */}
          <div className="col-12 col-md-7">
            <h2 className="qb-brand mb-2">
              Quick
              <span style={{ color: 'var(--qb-primary)' }}>
                Bite
              </span>
            </h2>

            <p className="text-white-50 mb-0">
              Delicious food, delivered to your doorstep.
            </p>
          </div>

          {/* Application information */}
          <div className="col-12 col-md-5">
            <h6 className="fw-semibold mb-2">
              QuickBite
            </h6>

            <p className="text-white-50 small mb-1">
              Food Delivery Application
            </p>

            <p className="text-white-50 small mb-0">
              Java Full Stack Project
            </p>
          </div>

        </div>

        <hr className="border-secondary my-4" />

        {/* Copyright */}
        <div className="text-center">
          <p className="text-white-50 small mb-0">
            &copy; {currentYear} QuickBite.
            All rights reserved.
          </p>
        </div>

      </div>
    </footer>
  )
}

export default Footer
