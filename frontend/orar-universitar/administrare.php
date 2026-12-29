<?php
/**
 * Administrarea orarului din WordPress, prin API-ul backend-ului.
 * Utilizatorul se autentifică cu contul lui din backend (ADMIN sau SECRETAR), ca jurnalul
 * de audit să arate cine a făcut modificarea. Parola nu se salvează, doar token-ul, cât e valabil.
 */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

const ORAR_DREPT         = 'read';       // consultare: orice cont WordPress
const ORAR_DREPT_SCRIERE = 'edit_pages'; // modificare: Editor și Administrator

add_action(
	'admin_menu',
	function () {
		add_menu_page( 'Administrare orar', 'Orar', ORAR_DREPT, 'orar-administrare', 'orar_pagina_administrare', 'dashicons-calendar-alt', 21 );
		add_submenu_page( 'orar-administrare', 'Administrare orar', 'Activități', ORAR_DREPT, 'orar-administrare', 'orar_pagina_administrare' );
	}
);

/* ---------- Comunicarea cu backend-ul ---------- */

function orar_cheie( $nume ) {
	return 'orar_' . $nume . '_' . get_current_user_id();
}

/** Rolul contului din backend, citit din token. Doar pentru afișare: drepturile le verifică backend-ul. */
function orar_rol() {
	$parti = explode( '.', (string) get_transient( orar_cheie( 'token' ) ) );
	$date  = isset( $parti[1] ) ? json_decode( (string) base64_decode( strtr( $parti[1], '-_', '+/' ) ), true ) : null; // phpcs:ignore WordPress.PHP.DiscouragedPHPFunctions
	return is_array( $date ) && is_string( $date['roles'][0] ?? null ) ? $date['roles'][0] : '';
}

/** Trimite o cerere la API. Întoarce corpul decodat sau WP_Error cu mesajul backend-ului. */
function orar_api( $metoda, $cale, $corp = null ) {
	$argumente = array(
		'method'  => $metoda,
		'timeout' => 10,
		'headers' => array( 'Accept' => 'application/json' ),
	);
	$token = get_transient( orar_cheie( 'token' ) );
	if ( $token && '/api/auth/login' !== $cale ) {
		$argumente['headers']['Authorization'] = 'Bearer ' . $token;
	}
	if ( null !== $corp ) {
		$argumente['headers']['Content-Type'] = 'application/json';
		$argumente['body']                    = wp_json_encode( $corp );
	}
	$raspuns = wp_remote_request( orar_url_api() . $cale, $argumente );
	if ( is_wp_error( $raspuns ) ) {
		return new WP_Error( 'orar_conexiune', 'Backend-ul nu răspunde. Verifică dacă este pornit.' );
	}
	$cod  = (int) wp_remote_retrieve_response_code( $raspuns );
	$date = json_decode( wp_remote_retrieve_body( $raspuns ), true );
	if ( $cod >= 200 && $cod < 300 ) {
		return is_array( $date ) ? $date : array();
	}
	if ( 401 === $cod && '/api/auth/login' !== $cale ) {
		delete_transient( orar_cheie( 'token' ) );
		return new WP_Error( 'orar_401', 'Sesiunea a expirat. Autentifică-te din nou.' );
	}
	if ( 403 === $cod ) {
		return new WP_Error( 'orar_403', 0 === strpos( $cale, '/api/utilizatori' )
			? 'Doar un cont ADMIN din backend poate administra utilizatorii.'
			: 'Contul tău din backend nu are rolul ADMIN sau SECRETAR.' );
	}
	$mesaj = is_array( $date ) && ! empty( $date['message'] ) ? $date['message'] : 'Backend-ul a răspuns cu codul HTTP ' . $cod . '.';
	if ( is_array( $date ) && ! empty( $date['detalii'] ) ) {
		$mesaj .= ' ' . implode( '; ', (array) $date['detalii'] );
	}
	return new WP_Error( 'orar_' . $cod, $mesaj );
}

/* ---------- Acțiuni (POST) ---------- */

/** Doar ADMIN și SECRETAR modifică; PROFESOR doar consultă. Backend-ul verifică și el rolul. */
function orar_poate_modifica() {
	return current_user_can( ORAR_DREPT_SCRIERE ) && in_array( orar_rol(), array( 'ADMIN', 'SECRETAR' ), true );
}

function orar_verifica( $actiune ) {
	if ( ! current_user_can( ORAR_DREPT ) ) {
		wp_die( 'Nu ai drepturi pentru această acțiune.', 403 );
	}
	if ( ! in_array( $actiune, array( 'orar_login', 'orar_logout' ), true ) && ! orar_poate_modifica() ) {
		wp_die( 'Contul tău poate doar consulta orarul.', 403 );
	}
	check_admin_referer( $actiune );
}

/** Salvează mesajul pentru pagina următoare și redirecționează. */
function orar_inapoi( $tip, $mesaj, $parametri = array(), $valori = null ) {
	set_transient( orar_cheie( 'mesaj' ), array( $tip, $mesaj, $valori ), 60 );
	$pagina = orar_post( 'pagina' );
	if ( 'orar-administrare' !== $pagina && ! isset( orar_nomenclatoare()[ $pagina ] ) ) {
		$pagina = 'orar-administrare';
	}
	wp_safe_redirect( add_query_arg( $parametri, admin_url( 'admin.php?page=' . $pagina ) ) );
	exit;
}

function orar_post( $camp ) {
	// phpcs:ignore WordPress.Security.NonceVerification.Missing -- verificat în orar_verifica().
	return isset( $_POST[ $camp ] ) && is_string( $_POST[ $camp ] ) ? sanitize_text_field( wp_unslash( $_POST[ $camp ] ) ) : '';
}

add_action(
	'admin_post_orar_login',
	function () {
		orar_verifica( 'orar_login' );
		// Parola se trimite exact cum a fost scrisă: sanitizarea i-ar putea schimba caracterele.
		// phpcs:ignore WordPress.Security.NonceVerification.Missing, WordPress.Security.ValidatedSanitizedInput
		$parola   = isset( $_POST['parola'] ) && is_string( $_POST['parola'] ) ? wp_unslash( $_POST['parola'] ) : '';
		$utilizator = orar_post( 'utilizator' );
		$rezultat = orar_api( 'POST', '/api/auth/login', array( 'username' => $utilizator, 'parola' => $parola ) );
		if ( is_wp_error( $rezultat ) ) {
			orar_inapoi( 'error', $rezultat->get_error_message() );
		}
		$secunde = strtotime( $rezultat['expiraLa'] ?? '' ) - time() - 30;
		if ( empty( $rezultat['token'] ) || $secunde <= 0 ) {
			orar_inapoi( 'error', 'Răspuns neașteptat de la autentificare.' );
		}
		set_transient( orar_cheie( 'token' ), $rezultat['token'], $secunde );
		set_transient( orar_cheie( 'cont' ), $utilizator, $secunde );
		orar_inapoi( 'success', 'Te-ai autentificat ca ' . $utilizator . '.' );
	}
);

add_action(
	'admin_post_orar_logout',
	function () {
		orar_verifica( 'orar_logout' );
		delete_transient( orar_cheie( 'token' ) );
		orar_inapoi( 'success', 'Te-ai deconectat de la backend.' );
	}
);

add_action(
	'admin_post_orar_salveaza',
	function () {
		orar_verifica( 'orar_salveaza' );
		$corp = array();
		foreach ( array( 'disciplinaId', 'grupaId', 'salaId', 'cadruId', 'zi', 'oraInceput', 'oraSfarsit', 'anUniversitar' ) as $camp ) {
			$corp[ $camp ] = orar_post( $camp );
		}
		$id       = orar_post( 'id' );
		$rezultat = $id
			? orar_api( 'PUT', '/api/orar/' . rawurlencode( $id ), $corp )
			: orar_api( 'POST', '/api/orar', $corp );
		if ( is_wp_error( $rezultat ) ) {
			orar_inapoi( 'error', $rezultat->get_error_message(), array( 'editeaza' => $id ? rawurlencode( $id ) : 'nou' ), $corp );
		}
		orar_goleste_cache();
		orar_inapoi( 'success', $id ? 'Activitatea a fost modificată.' : 'Activitatea a fost adăugată.', array( 'an' => rawurlencode( $corp['anUniversitar'] ) ) );
	}
);

add_action(
	'admin_post_orar_sterge',
	function () {
		orar_verifica( 'orar_sterge' );
		$rezultat = orar_api( 'DELETE', '/api/orar/' . rawurlencode( orar_post( 'id' ) ) );
		if ( is_wp_error( $rezultat ) ) {
			orar_inapoi( 'error', $rezultat->get_error_message() );
		}
		orar_goleste_cache();
		orar_inapoi( 'success', 'Activitatea a fost ștearsă.', array( 'an' => rawurlencode( orar_post( 'an' ) ) ) );
	}
);

/* ---------- Pagina ---------- */

function orar_get( $camp ) {
	// phpcs:ignore WordPress.Security.NonceVerification.Recommended -- doar navigare.
	return isset( $_GET[ $camp ] ) && is_string( $_GET[ $camp ] ) ? sanitize_text_field( wp_unslash( $_GET[ $camp ] ) ) : '';
}

function orar_formular_post( $actiune, $extra = '' ) {
	echo '<form method="post" action="' . esc_url( admin_url( 'admin-post.php' ) ) . '" ' . $extra . '>'; // phpcs:ignore WordPress.Security.EscapeOutput -- doar atribute fixe.
	echo '<input type="hidden" name="action" value="' . esc_attr( $actiune ) . '">';
	echo '<input type="hidden" name="pagina" value="' . esc_attr( orar_get( 'page' ) ) . '">';
	wp_nonce_field( $actiune );
}

/**
 * Titlul, mesajul și autentificarea, comune tuturor paginilor.
 *
 * @return array{0: bool, 1: array|null} Dacă e autentificat și valorile completate înainte de o eroare.
 */
function orar_antet( $titlu, $text_adauga ) {
	$mesaj = get_transient( orar_cheie( 'mesaj' ) );
	delete_transient( orar_cheie( 'mesaj' ) );
	$autentificat = (bool) get_transient( orar_cheie( 'token' ) );

	echo '<div class="wrap"><h1 class="wp-heading-inline">' . esc_html( $titlu ) . '</h1>';
	if ( $autentificat && $text_adauga && orar_poate_modifica() && ! orar_get( 'editeaza' ) ) {
		echo ' <a class="page-title-action" href="' . esc_url( orar_adresa( array( 'editeaza' => 'nou' ) ) ) . '">' . esc_html( $text_adauga ) . '</a>';
	}
	echo '<hr class="wp-header-end">';
	if ( is_array( $mesaj ) ) {
		echo '<div class="notice notice-' . esc_attr( $mesaj[0] ) . '"><p>' . esc_html( $mesaj[1] ) . '</p></div>';
	}
	if ( ! $autentificat ) {
		orar_vedere_login();
	} elseif ( ! orar_get( 'editeaza' ) ) {
		orar_formular_post( 'orar_logout', 'style="float:right;margin-left:32px"' );
		echo 'Cont: <strong>' . esc_html( (string) get_transient( orar_cheie( 'cont' ) ) ) . '</strong> ' . esc_html( orar_rol() ) . ' <button class="button-link">Deconectare</button></form>';
		if ( ! orar_poate_modifica() ) {
			$motiv = in_array( orar_rol(), array( 'ADMIN', 'SECRETAR' ), true )
				? 'Contul tău de WordPress are doar drept de consultare. Pentru modificări este nevoie de rolul Editor.'
				: 'Contul de profesor poate doar consulta datele.';
			echo '<div class="notice notice-info inline"><p>' . esc_html( $motiv ) . '</p></div>';
		}
	}
	return array( $autentificat, is_array( $mesaj ) ? $mesaj[2] : null );
}

/** Adresa paginii curente de administrare, cu alți parametri. */
function orar_adresa( $parametri = array() ) {
	return add_query_arg( array_map( 'rawurlencode', $parametri ), admin_url( 'admin.php?page=' . rawurlencode( orar_get( 'page' ) ) ) );
}

function orar_eroare( $eroare ) {
	echo '<div class="notice notice-error"><p>' . esc_html( $eroare->get_error_message() ) . '</p></div>';
}

function orar_pagina_administrare() {
	list( $autentificat, $valori ) = orar_antet( 'Orar', 'Adaugă activitate' );
	if ( $autentificat && orar_get( 'editeaza' ) && orar_poate_modifica() ) {
		orar_vedere_formular( orar_get( 'editeaza' ), $valori );
	} elseif ( $autentificat ) {
		orar_vedere_lista();
	}
	echo '</div>';
}

function orar_vedere_login() {
	echo '<p>Autentifică-te cu contul tău din backend-ul de orar (rol ADMIN sau SECRETAR).</p>';
	orar_formular_post( 'orar_login' );
	echo '<table class="form-table"><tr><th><label for="utilizator">Utilizator</label></th><td><input class="regular-text" id="utilizator" name="utilizator" autocomplete="username" required></td></tr>';
	echo '<tr><th><label for="parola">Parolă</label></th><td><input class="regular-text" id="parola" name="parola" type="password" autocomplete="current-password" required></td></tr></table>';
	submit_button( 'Autentificare' );
	echo '</form>';
}

function orar_vedere_lista() {
	$date = orar_api( 'GET', '/api/orar' );
	if ( is_wp_error( $date ) ) {
		echo '<div class="notice notice-error"><p>' . esc_html( $date->get_error_message() ) . '</p></div>';
		return;
	}
	$ani   = orar_optiuni( $date, 'anUniversitar' );
	$an    = in_array( orar_get( 'an' ), $ani, true ) ? orar_get( 'an' ) : ( $ani[0] ?? '' );
	$grupe = orar_optiuni( $date, 'grupa' );
	$grupa = in_array( orar_get( 'grupa' ), $grupe, true ) ? orar_get( 'grupa' ) : '';

	echo '<form method="get"><input type="hidden" name="page" value="orar-administrare"><p>';
	echo '<label>An universitar <select name="an">';
	foreach ( $ani as $v ) {
		echo '<option' . selected( $v, $an, false ) . '>' . esc_html( $v ) . '</option>';
	}
	echo '</select></label> <label>Grupa <select name="grupa"><option value="">Toate</option>';
	foreach ( $grupe as $v ) {
		echo '<option' . selected( $v, $grupa, false ) . '>' . esc_html( $v ) . '</option>';
	}
	echo '</select></label> <button class="button">Filtrează</button></p></form>';

	$date  = array_filter(
		$date,
		function ( $i ) use ( $an, $grupa ) {
			return $i['anUniversitar'] === $an && ( '' === $grupa || $i['grupa'] === $grupa );
		}
	);
	$ordine = array_flip( orar_zile() );
	usort(
		$date,
		function ( $a, $b ) use ( $ordine ) {
			return array( $ordine[ $a['zi'] ], $a['interval'], $a['grupa'] ) <=> array( $ordine[ $b['zi'] ], $b['interval'], $b['grupa'] );
		}
	);

	$modifica = orar_poate_modifica();
	$coloane  = array( 'Ziua', 'Interval', 'Disciplina', 'Tip', 'Grupa', 'Sala', 'Cadru didactic' );
	if ( $modifica ) {
		$coloane[] = 'Acțiuni';
	}
	echo '<table class="wp-list-table widefat striped"><thead><tr>';
	foreach ( $coloane as $titlu ) {
		echo '<th scope="col">' . esc_html( $titlu ) . '</th>';
	}
	echo '</tr></thead><tbody>';
	if ( ! $date ) {
		echo '<tr><td colspan="' . count( $coloane ) . '">Nicio activitate.</td></tr>';
	}
	foreach ( $date as $i ) {
		echo '<tr>';
		foreach ( array( 'zi', 'interval', 'disciplina', 'tip', 'grupa', 'sala', 'cadruDidactic' ) as $camp ) {
			echo '<td>' . esc_html( $i[ $camp ] ?? '–' ) . '</td>';
		}
		if ( ! $modifica ) {
			echo '</tr>';
			continue;
		}
		echo '<td><a class="button button-small" href="' . esc_url( admin_url( 'admin.php?page=orar-administrare&editeaza=' . rawurlencode( $i['id'] ) ) ) . '">Modifică</a> ';
		$intrebare = 'Ștergi definitiv ' . $i['disciplina'] . ', ' . $i['zi'] . ' ' . $i['interval'] . ', grupa ' . $i['grupa'] . '?';
		orar_formular_post( 'orar_sterge', 'style="display:inline" data-intrebare="' . esc_attr( $intrebare ) . '" onsubmit="return confirm(this.dataset.intrebare)"' );
		echo '<input type="hidden" name="id" value="' . esc_attr( $i['id'] ) . '"><input type="hidden" name="an" value="' . esc_attr( $an ) . '">';
		echo '<button class="button button-small button-link-delete">Șterge</button></form></td></tr>';
	}
	echo '</tbody></table>';
}

/** @param string $id "nou" sau id-ul intrării. @param array|null $valori Ce a completat utilizatorul, după o eroare. */
function orar_vedere_formular( $id, $valori ) {
	$nou = 'nou' === $id;
	$liste = array();
	foreach ( array( 'discipline', 'grupe', 'sali', 'cadre' ) as $nume ) {
		$liste[ $nume ] = orar_api( 'GET', '/api/' . $nume );
		if ( is_wp_error( $liste[ $nume ] ) ) {
			echo '<div class="notice notice-error"><p>' . esc_html( $liste[ $nume ]->get_error_message() ) . '</p></div>';
			return;
		}
	}

	// API-ul întoarce nume, dar primește id-uri: găsim id-urile după nume.
	if ( ! $nou && ! is_array( $valori ) ) {
		$i = orar_api( 'GET', '/api/orar/' . rawurlencode( $id ) );
		if ( is_wp_error( $i ) ) {
			echo '<div class="notice notice-error"><p>' . esc_html( $i->get_error_message() ) . '</p></div>';
			return;
		}
		$ore    = array_map( 'trim', explode( '-', $i['interval'] ) );
		$valori = array(
			'disciplinaId'  => orar_gaseste( $liste['discipline'], array( 'nume' => $i['disciplina'], 'tip' => $i['tip'], 'cicluStudii' => $i['cicluStudii'] ) ),
			'grupaId'       => orar_gaseste( $liste['grupe'], array( 'codGrupa' => $i['grupa'], 'anStudiu' => $i['anStudiu'], 'cicluStudii' => $i['cicluStudii'] ) ),
			'salaId'        => orar_gaseste( $liste['sali'], array( 'numeSala' => $i['sala'] ) ),
			'cadruId'       => orar_gaseste( $liste['cadre'], array( 'nume' => $i['cadruDidactic'] ) ),
			'zi'            => remove_accents( $i['zi'] ),
			'oraInceput'    => substr( $ore[0], 0, 5 ),
			'oraSfarsit'    => substr( $ore[1] ?? '', 0, 5 ),
			'anUniversitar' => $i['anUniversitar'],
		);
	}
	if ( ! is_array( $valori ) ) {
		$anul   = (int) wp_date( 'Y' ) - ( (int) wp_date( 'n' ) < 9 ? 1 : 0 );
		$valori = array( 'anUniversitar' => $anul . '-' . ( $anul + 1 ) );
	}

	$zile = array();
	foreach ( orar_zile() as $zi ) {
		$zile[ remove_accents( $zi ) ] = $zi;
	}
	$eticheta_ciclu = function ( $c ) {
		return 'Licenta' === $c ? 'Licență' : $c;
	};

	echo '<h2>' . ( $nou ? 'Activitate nouă' : 'Modifică activitatea' ) . '</h2>';
	orar_formular_post( 'orar_salveaza' );
	echo '<input type="hidden" name="id" value="' . esc_attr( $nou ? '' : $id ) . '"><table class="form-table">';
	orar_camp_select( 'disciplinaId', 'Disciplina', orar_etichete( $liste['discipline'], function ( $d ) use ( $eticheta_ciclu ) {
		return $d['nume'] . ' – ' . $d['tip'] . ' (' . $eticheta_ciclu( $d['cicluStudii'] ) . ')';
	} ), $valori );
	orar_camp_select( 'grupaId', 'Grupa', orar_etichete( $liste['grupe'], function ( $g ) use ( $eticheta_ciclu ) {
		return $g['codGrupa'] . ' (' . $eticheta_ciclu( $g['cicluStudii'] ) . ', anul ' . $g['anStudiu'] . ')';
	} ), $valori );
	orar_camp_select( 'salaId', 'Sala', orar_etichete( $liste['sali'], function ( $s ) {
		return $s['numeSala'] . ( empty( $s['cladire'] ) ? '' : ' (' . $s['cladire'] . ')' );
	} ), $valori );
	orar_camp_select( 'cadruId', 'Cadru didactic', orar_etichete( $liste['cadre'], function ( $c ) {
		return $c['nume'];
	} ), $valori );
	orar_camp_select( 'zi', 'Ziua', $zile, $valori );
	orar_camp_text( 'oraInceput', 'Ora de început', 'required type="time"', $valori );
	orar_camp_text( 'oraSfarsit', 'Ora de sfârșit', 'required type="time"', $valori );
	orar_camp_text( 'anUniversitar', 'An universitar', 'required type="text" pattern="\d{4}-\d{4}" title="De exemplu 2026-2027"', $valori );
	echo '</table><p class="submit"><button class="button button-primary">Salvează</button> ';
	echo '<a class="button" href="' . esc_url( admin_url( 'admin.php?page=orar-administrare' ) ) . '">Renunță</a></p></form>';
}

function orar_gaseste( $lista, $conditii ) {
	foreach ( $lista as $element ) {
		$potrivit = true;
		foreach ( $conditii as $camp => $valoare ) {
			$potrivit = $potrivit && orar_egal( $element[ $camp ] ?? '', $valoare );
		}
		if ( $potrivit ) {
			return $element['id'];
		}
	}
	return '';
}

function orar_etichete( $lista, $functie ) {
	$rezultat = array();
	foreach ( $lista as $element ) {
		$rezultat[ $element['id'] ] = $functie( $element );
	}
	natcasesort( $rezultat );
	return $rezultat;
}

function orar_camp_select( $nume, $titlu, $optiuni, $valori ) {
	echo '<tr><th><label for="' . esc_attr( $nume ) . '">' . esc_html( $titlu ) . '</label></th><td><select required id="' . esc_attr( $nume ) . '" name="' . esc_attr( $nume ) . '"><option value="">Alege…</option>';
	foreach ( $optiuni as $cheie => $text ) {
		echo '<option value="' . esc_attr( $cheie ) . '"' . selected( (string) $cheie, (string) ( $valori[ $nume ] ?? '' ), false ) . '>' . esc_html( $text ) . '</option>';
	}
	echo '</select></td></tr>';
}

function orar_camp_text( $nume, $titlu, $atribute, $valori ) {
	echo '<tr><th><label for="' . esc_attr( $nume ) . '">' . esc_html( $titlu ) . '</label></th><td><input ' . $atribute . ' id="' . esc_attr( $nume ) . '" name="' . esc_attr( $nume ) . '" value="' . esc_attr( $valori[ $nume ] ?? '' ) . '"></td></tr>'; // phpcs:ignore WordPress.Security.EscapeOutput -- atribute fixe.
}
