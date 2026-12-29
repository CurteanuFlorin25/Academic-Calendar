<?php
/**
 * Plugin Name: Orar Universitar
 * Description: Afișează orarul din Backend-Orar (Spring Boot) prin shortcode-ul [orar], cu filtre și export CSV.
 * Version: 1.4.0
 * Requires at least: 6.0
 * Requires PHP: 7.4
 * Text Domain: orar-universitar
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

const ORAR_VERSIUNE     = '1.4.0';
const ORAR_URL_IMPLICIT = 'http://127.0.0.1:8081';
const ORAR_CACHE        = 'orar_date';
const ORAR_COPIE        = 'orar_ultima_copie';
const ORAR_CACHE_SEC    = 60;

if ( is_admin() ) {
	require_once __DIR__ . '/administrare.php';
	require_once __DIR__ . '/nomenclatoare.php';
	require_once __DIR__ . '/aranjare-site.php';
}

/** Filtrele: parametrul din URL => [câmpul din răspunsul API, eticheta, parametrul API]. */
function orar_filtre() {
	return array(
		'orar_anuniv'   => array( 'anUniversitar', 'An universitar', 'anUniversitar' ),
		'orar_ciclu'    => array( 'cicluStudii', 'Ciclu', 'ciclu' ),
		'orar_an'       => array( 'anStudiu', 'An de studiu', 'an' ),
		'orar_grupa'    => array( 'grupa', 'Grupa', 'grupa' ),
		'orar_profesor' => array( 'cadruDidactic', 'Cadru didactic', 'profesor' ),
		'orar_zi'       => array( 'zi', 'Ziua', 'zi' ),
	);
}

function orar_url_api() {
	return untrailingslashit( get_option( 'orar_api_url', ORAR_URL_IMPLICIT ) );
}

/** Cere orarul de la backend. Întoarce lista de intrări sau WP_Error. */
function orar_cere_api() {
	$raspuns = wp_remote_get(
		orar_url_api() . '/api/orar',
		array(
			'timeout' => 5,
			'headers' => array( 'Accept' => 'application/json' ),
		)
	);
	if ( is_wp_error( $raspuns ) ) {
		return $raspuns;
	}
	$cod = wp_remote_retrieve_response_code( $raspuns );
	if ( 200 !== $cod ) {
		return new WP_Error( 'orar_http', 'Backend-ul a răspuns cu codul HTTP ' . $cod . '.' );
	}
	$date = json_decode( wp_remote_retrieve_body( $raspuns ), true );
	if ( ! is_array( $date ) || ( $date && ! isset( $date[0]['disciplina'], $date[0]['zi'] ) ) ) {
		return new WP_Error( 'orar_format', 'Răspunsul backend-ului nu are formatul așteptat.' );
	}
	return $date;
}

/**
 * Orarul, din cache sau de la backend. Dacă backend-ul e oprit, folosește ultima copie reușită.
 *
 * @return array{date: array|null, vechi: string|null} "vechi" = momentul copiei, dacă nu e la zi.
 */
function orar_date() {
	$cache = get_transient( ORAR_CACHE );
	if ( is_array( $cache ) ) {
		return $cache;
	}
	$date = orar_cere_api();
	if ( ! is_wp_error( $date ) ) {
		$rezultat = array( 'date' => $date, 'vechi' => null );
		update_option( ORAR_COPIE, array( 'date' => $date, 'moment' => time() ), false );
		set_transient( ORAR_CACHE, $rezultat, ORAR_CACHE_SEC );
		return $rezultat;
	}
	$copie    = get_option( ORAR_COPIE );
	$rezultat = is_array( $copie )
		? array( 'date' => $copie['date'], 'vechi' => wp_date( 'd.m.Y H:i', $copie['moment'] ) )
		: array( 'date' => null, 'vechi' => null );
	// Scurt, ca vizitatorii să nu aștepte timeout-ul la fiecare pagină cât timp backend-ul e oprit.
	set_transient( ORAR_CACHE, $rezultat, 15 );
	return $rezultat;
}

/** Valorile distincte ale unui câmp, sortate. */
function orar_optiuni( $date, $camp ) {
	$valori = array_unique( array_filter( array_map( 'strval', array_column( $date, $camp ) ), 'strlen' ) );
	if ( 'zi' === $camp ) {
		return array_values( array_intersect( orar_zile(), $valori ) );
	}
	natcasesort( $valori );
	$valori = array_values( $valori );
	return 'anUniversitar' === $camp ? array_reverse( $valori ) : $valori;
}

function orar_zile() {
	return array( 'Luni', 'Marți', 'Miercuri', 'Joi', 'Vineri', 'Sâmbătă', 'Duminică' );
}

/** Compară fără diacritice și majuscule, ca [orar zi="marti"] să funcționeze. */
function orar_egal( $a, $b ) {
	return strtolower( remove_accents( (string) $a ) ) === strtolower( remove_accents( (string) $b ) );
}

add_shortcode( 'orar', 'orar_shortcode' );

/**
 * [orar]                      toate intrările, cu filtre
 * [orar grupa="2B"]           filtru preselectat
 * [orar grupa="2B" filtre="nu"] fără formularul de filtrare
 */
function orar_shortcode( $atribute ) {
	wp_enqueue_style( 'orar-universitar', plugins_url( 'orar.css', __FILE__ ), array(), ORAR_VERSIUNE );

	$atribute = shortcode_atts(
		array( 'anuniv' => '', 'ciclu' => '', 'an' => '', 'grupa' => '', 'profesor' => '', 'zi' => '', 'filtre' => 'da' ),
		$atribute,
		'orar'
	);
	$cu_filtre = 'nu' !== strtolower( $atribute['filtre'] );
	$sursa     = orar_date();

	if ( null === $sursa['date'] ) {
		return '<p class="orar-mesaj" role="status">Orarul nu este disponibil momentan. Încearcă din nou peste câteva minute.</p>';
	}

	$optiuni = array();
	$ales    = array();
	foreach ( orar_filtre() as $param => $f ) {
		$optiuni[ $param ] = orar_optiuni( $sursa['date'], $f[0] );
		$scurt             = substr( $param, 5 );
		$valoare           = $atribute[ $scurt ];
		// phpcs:ignore WordPress.Security.NonceVerification.Recommended -- filtrare publică, doar citire.
		if ( $cu_filtre && isset( $_GET[ $param ] ) && is_string( $_GET[ $param ] ) ) {
			$valoare = sanitize_text_field( wp_unslash( $_GET[ $param ] ) ); // phpcs:ignore WordPress.Security.NonceVerification.Recommended
		} elseif ( '' === $valoare && 'orar_anuniv' === $param && $optiuni[ $param ] ) {
			$valoare = $optiuni[ $param ][0]; // implicit, cel mai recent an universitar
		}
		$ales[ $param ] = $valoare;
	}

	$intrari = array_filter(
		$sursa['date'],
		function ( $i ) use ( $ales ) {
			foreach ( orar_filtre() as $param => $f ) {
				if ( '' !== $ales[ $param ] && ! orar_egal( $i[ $f[0] ] ?? '', $ales[ $param ] ) ) {
					return false;
				}
			}
			return true;
		}
	);
	usort(
		$intrari,
		function ( $a, $b ) {
			return strcmp( $a['interval'] . $a['grupa'], $b['interval'] . $b['grupa'] );
		}
	);

	ob_start();
	echo '<div class="orar">';
	if ( $sursa['vechi'] ) {
		echo '<p class="orar-mesaj" role="status">Serverul de orar nu răspunde. Este afișată copia din ' . esc_html( $sursa['vechi'] ) . '.</p>';
	}
	if ( $cu_filtre ) {
		orar_formular( $optiuni, $ales );
	}
	orar_tabele( $intrari );
	if ( $intrari && ! $sursa['vechi'] ) {
		echo '<p class="orar-export"><a href="' . esc_url( orar_url_csv( $ales ) ) . '">Descarcă CSV</a></p>';
	}
	echo '</div>';
	return ob_get_clean();
}

function orar_formular( $optiuni, $ales ) {
	$pagina = get_permalink();
	echo '<form class="orar-filtre" method="get" action="' . esc_url( $pagina ) . '">';
	// La permalink-uri simple (?page_id=5), formularul GET ar pierde parametrii din action.
	wp_parse_str( (string) wp_parse_url( $pagina, PHP_URL_QUERY ), $din_url );
	foreach ( $din_url as $cheie => $valoare ) {
		if ( is_string( $valoare ) ) {
			echo '<input type="hidden" name="' . esc_attr( $cheie ) . '" value="' . esc_attr( $valoare ) . '">';
		}
	}
	foreach ( orar_filtre() as $param => $f ) {
		echo '<label>' . esc_html( $f[1] ) . '<select name="' . esc_attr( $param ) . '"><option value="">Toate</option>';
		foreach ( $optiuni[ $param ] as $v ) {
			echo '<option value="' . esc_attr( $v ) . '"' . selected( orar_egal( $v, $ales[ $param ] ), true, false ) . '>' . esc_html( $v ) . '</option>';
		}
		echo '</select></label>';
	}
	echo '<div class="orar-butoane"><button type="submit">Filtrează</button> <a href="' . esc_url( $pagina ) . '">Resetează</a></div></form>';
}

function orar_tabele( $intrari ) {
	if ( ! $intrari ) {
		echo '<p class="orar-mesaj" role="status">Nicio activitate pentru filtrele alese.</p>';
		return;
	}
	$coloane = array(
		'interval'      => 'Interval',
		'disciplina'    => 'Disciplina',
		'tip'           => 'Tip',
		'grupa'         => 'Grupa',
		'sala'          => 'Sala',
		'cadruDidactic' => 'Cadru didactic',
	);
	foreach ( orar_zile() as $zi ) {
		$ale_zilei = array_filter(
			$intrari,
			function ( $i ) use ( $zi ) {
				return $i['zi'] === $zi;
			}
		);
		if ( ! $ale_zilei ) {
			continue;
		}
		echo '<h3>' . esc_html( $zi ) . '</h3><table class="orar-tabel"><thead><tr>';
		foreach ( $coloane as $titlu ) {
			echo '<th scope="col">' . esc_html( $titlu ) . '</th>';
		}
		echo '</tr></thead><tbody>';
		foreach ( $ale_zilei as $i ) {
			echo '<tr>';
			foreach ( $coloane as $camp => $titlu ) {
				echo '<td data-titlu="' . esc_attr( $titlu ) . '">' . esc_html( $i[ $camp ] ?? '–' ) . '</td>';
			}
			echo '</tr>';
		}
		echo '</tbody></table>';
	}
}

/** Link către exportul CSV. API-ul vrea numele din enum (Licenta, Marti), nu eticheta cu diacritice. */
function orar_url_csv( $ales ) {
	$parametri = array( 'format' => 'csv' );
	foreach ( orar_filtre() as $param => $f ) {
		if ( '' !== $ales[ $param ] ) {
			$v                   = in_array( $f[2], array( 'ciclu', 'zi' ), true ) ? remove_accents( $ales[ $param ] ) : $ales[ $param ];
			$parametri[ $f[2] ] = rawurlencode( $v );
		}
	}
	return add_query_arg( $parametri, orar_url_api() . '/api/export/orar' );
}

/** Sigla din antet e mică: o centrăm la mărimea ei, în loc să fie întinsă ca o fotografie. */
add_action(
	'wp_enqueue_scripts',
	function () {
		$antet = get_theme_mod( 'header_image_data' );
		$id    = is_object( $antet ) ? (int) ( $antet->attachment_id ?? 0 ) : 0;
		if ( $id && $id === (int) get_option( 'orar_sigla_id' ) ) {
			wp_register_style( 'orar-antet', false, array(), ORAR_VERSIUNE );
			wp_enqueue_style( 'orar-antet' );
			wp_add_inline_style( 'orar-antet', '.below-nav-img{background:#fff;text-align:center}.below-nav-img img{display:inline-block;width:auto;max-width:80%;height:auto;margin:24px 0}' );
		}
	},
	20
);

/** Fără widgeturi în bara laterală, conținutul temei ocupă toată lățimea. */
add_action(
	'wp_enqueue_scripts',
	function () {
		if ( 'responsiveblogily' === get_template() && ! is_active_sidebar( 'sidebar-1' ) ) {
			wp_register_style( 'orar-latime', false, array(), ORAR_VERSIUNE );
			wp_enqueue_style( 'orar-latime' );
			wp_add_inline_style( 'orar-latime', '#primary.featured-content{float:none;width:100%;max-width:100%}' );
		}
	},
	20
);

/* ---------- Pagina de setări ---------- */

add_action(
	'admin_menu',
	function () {
		add_options_page( 'Orar Universitar', 'Orar Universitar', 'manage_options', 'orar-universitar', 'orar_pagina_setari' );
	}
);

add_action(
	'admin_init',
	function () {
		register_setting(
			'orar_universitar',
			'orar_api_url',
			array(
				'type'              => 'string',
				'default'           => ORAR_URL_IMPLICIT,
				'sanitize_callback' => function ( $url ) {
					$url = untrailingslashit( esc_url_raw( trim( (string) $url ), array( 'http', 'https' ) ) );
					return $url ? $url : ORAR_URL_IMPLICIT;
				},
			)
		);
	}
);

add_action( 'add_option_orar_api_url', 'orar_goleste_cache' );
add_action( 'update_option_orar_api_url', 'orar_goleste_cache' );
function orar_goleste_cache() {
	delete_transient( ORAR_CACHE );
}

function orar_pagina_setari() {
	$test = orar_cere_api();
	orar_goleste_cache();
	echo '<div class="wrap"><h1>Orar Universitar</h1>';
	if ( is_wp_error( $test ) ) {
		echo '<div class="notice notice-error inline"><p>Fără conexiune la backend: ' . esc_html( $test->get_error_message() ) . '</p></div>';
	} else {
		echo '<div class="notice notice-success inline"><p>Conectat la backend. Intrări în orar: ' . count( $test ) . '.</p></div>';
	}
	echo '<form method="post" action="options.php">';
	settings_fields( 'orar_universitar' );
	echo '<table class="form-table"><tr><th scope="row"><label for="orar_api_url">Adresa backend-ului</label></th><td>';
	echo '<input name="orar_api_url" id="orar_api_url" type="url" class="regular-text" value="' . esc_attr( orar_url_api() ) . '">';
	echo '<p class="description">Fără /api la final. Implicit: ' . esc_html( ORAR_URL_IMPLICIT ) . '</p></td></tr></table>';
	submit_button();
	echo '</form><p>Pune <code>[orar]</code> într-o pagină. Variante: <code>[orar grupa="2B"]</code>, <code>[orar grupa="2B" filtre="nu"]</code>.</p>';
	orar_sectiune_aranjare();
	echo '</div>';
}
